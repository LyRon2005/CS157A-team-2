package sjsuclassrooms.servlet;

import java.io.IOException;
import java.sql.SQLException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.model.User;
import sjsuclassrooms.dao.AdminLocationDAO;

@WebServlet("/api/admin-status")
public final class AdminStatusServlet extends HttpServlet {
    private AdminLocationDAO locations;

    @Override
    public void init() throws ServletException {
        try {
            locations = new AdminLocationDAO(Database.forServer());
        } catch (Exception error) {
            throw new ServletException("Admin configuration failed.", error);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = UserSession.current(request);
        try {
            boolean isAdmin = user != null && locations.isAdmin(user.userId());
            HttpSupport.json(response, 200, "{\"isAdmin\":" + isAdmin + "}");
        } catch (SQLException error) {
            getServletContext().log("Admin status lookup failed.", error);
            HttpSupport.error(response, 503, "Administrator status is unavailable.");
        }
    }
}
