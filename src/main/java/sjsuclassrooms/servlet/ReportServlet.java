package sjsuclassrooms.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.model.User;
import sjsuclassrooms.dao.ReportDAO;

@WebServlet("/api/reports")
public final class ReportServlet extends HttpServlet {
    private ReportDAO reports;
    
    // Initializes the report database access object when the servlet starts.
    @Override
    public void init() throws ServletException {
        try {
            reports = new ReportDAO(Database.forServer());
        } catch (Exception error) {
            throw new ServletException("Report configuration failed.", error);
        }
    }

    // Validates the user request and submits a new report.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = UserSession.current(request);
        if (user == null) {
            HttpSupport.error(response, 401, "Sign in to submit a report.");
            return;
        }
        if (!UserSession.validToken(request) || !"SJSUClassrooms".equals(request.getHeader("X-Requested-With"))) {
            HttpSupport.error(response, 403, "Invalid session token or request.");
            return;
        }
        try {
            Map<String, String> form = HttpSupport.form(request);
            ReportDAO.Target target;
            try {
                target = ReportDAO.Target.valueOf(form.getOrDefault("reportType", ""));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Choose a building, classroom, or review.");
            }
            reports.submitReport(user.userId(), target, AdminForms.id(form.get("locationId")),
                    AdminForms.text(form.get("reportText"), 250, true));
            HttpSupport.json(response, 201, "{\"message\":\"Report submitted.\"}");
        } catch (IllegalArgumentException error) {
            HttpSupport.error(response, 400, error.getMessage());
        } catch (SQLIntegrityConstraintViolationException error) {
            HttpSupport.error(response, 409, "The report target is no longer available.");
        } catch (SQLException error) {
            getServletContext().log("Report submission failed.", error);
            HttpSupport.error(response, 503, "Could not submit the report.");
        }
    }
}
