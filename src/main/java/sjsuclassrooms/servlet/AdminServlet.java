package sjsuclassrooms.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.AdminDAO;
import sjsuclassrooms.model.User;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/admin/*")
public final class AdminServlet extends HttpServlet {
    private AdminDAO admins;
    @Override public void init() throws jakarta.servlet.ServletException {
        try { admins = new AdminDAO(Database.forServer()); }
        catch (Exception e) { throw new jakarta.servlet.ServletException(e); }
    }
    private User guard(HttpServletRequest q, HttpServletResponse r) throws IOException, SQLException {
        User u = UserSession.current(q);
        if (u == null) { HttpSupport.error(r, 401, "Sign in required."); return null; }
        if (!admins.isAdministrator(u.userId())) { HttpSupport.error(r, 403, "Administrator access required."); return null; }
        return u;
    }
    @Override protected void doGet(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            if (guard(q, r) == null) return;
            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (AdminDAO.ReportRow x : admins.reports()) {
                if (!first) json.append(','); first = false;
                json.append("{\"id\":").append(x.id())
                        .append(",\"reporter\":").append(HttpSupport.quote(x.reporter()))
                        .append(",\"location\":").append(HttpSupport.quote(x.location()))
                        .append(",\"text\":").append(HttpSupport.quote(x.text()))
                        .append(",\"status\":").append(HttpSupport.quote(x.status()))
                        .append(",\"resolvedBy\":").append(x.resolvedBy() == null ? "null" : HttpSupport.quote(x.resolvedBy()))
                        .append('}');
            }
            HttpSupport.json(r, 200, json.append(']').toString());
        } catch (SQLException e) { getServletContext().log("Admin database error", e); HttpSupport.error(r, 503, "Admin data is unavailable."); }
    }
    @Override protected void doPost(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            User u = guard(q, r); if (u == null) return;
            if (!UserSession.validToken(q)) { HttpSupport.error(r, 403, "Invalid session token."); return; }
            Map<String,String> f = HttpSupport.form(q);
            if (!"/resolve".equals(q.getPathInfo())) { HttpSupport.error(r, 404, "Admin route not found."); return; }
            if (!admins.resolve(Integer.parseInt(f.get("reportId")), u.userId())) { HttpSupport.error(r, 404, "Report not found."); return; }
            HttpSupport.json(r, 200, "{\"ok\":true}");
        } catch (IllegalArgumentException e) { HttpSupport.error(r, 400, e.getMessage()); }
        catch (SQLException e) { getServletContext().log("Admin database error", e); HttpSupport.error(r, 409, "The report could not be updated."); }
    }
}
