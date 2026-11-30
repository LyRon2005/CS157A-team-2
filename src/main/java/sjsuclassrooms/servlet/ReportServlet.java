package sjsuclassrooms.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.ReportDAO;
import sjsuclassrooms.model.User;

@WebServlet("/api/reports")

public class ReportServlet extends HttpServlet {

    private ReportDAO reportDAO;

    @Override
    public void init() throws ServletException {
        
    	try {
            reportDAO = new ReportDAO(Database.forServer());
        } 
        
        catch (Exception e) {
            throw new ServletException("Database connection failed.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    	
    	// checks if the current user is logged into the application
        User user = UserSession.current(request);

        if (user == null) {
            HttpSupport.error(response, 401, "Please log in first to submit a report");
            return;
        }

        // checks the session token
        if (!UserSession.validToken(request)) {
            HttpSupport.error(response, 403, "Invalid session token.");
            return;
        }

        if (!"SJSUClassrooms".equals(request.getHeader("X-Requested-With"))) {
            HttpSupport.error(response, 403, "Invalid request.");
            return;
        }

        request.setCharacterEncoding("UTF-8");

        String type = request.getParameter("reportType");
        String location = request.getParameter("locationId");
        String reportText = request.getParameter("reportText");

        // Validate the form
        if (!"Classroom".equals(type) && !"Building".equals(type)) {
            HttpSupport.error(response, 400, "Choose a report type.");
            return;
        }

        if (reportText == null || reportText.trim().isEmpty() || reportText.length() > 250) {
            HttpSupport.error(response, 400, "The report must be less than 250 characters. ");
            return;
        }

        try {
        	
            int locationId = Integer.parseInt(location);
            if (locationId <= 0) {
                HttpSupport.error(response, 400, "Invalid location ID.");
                return;
            }

            // Store report in MySQL
            reportDAO.submitReport(
                    user.userId(),
                    type,
                    locationId,
                    reportText.trim()
            );
            HttpSupport.json(response, 201, "{\"message\":\"Report has been submitted successfully\"}");

        } 
        
        catch (IllegalArgumentException e) {
            HttpSupport.error(response, 400, e.getMessage());
        } 
        
        catch (SQLException e) {
            HttpSupport.error(response, 503, "Couldn't submit the rreport");
        }
    }
}
