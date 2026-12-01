package sjsuclassrooms.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.AdminModerationDAO;

@WebServlet("/admin/moderation")
public final class AdminModerationServlet extends HttpServlet {
    private AdminModerationDAO moderation;

    // Initializes the moderation DAO when the servlet starts.
    @Override
    public void init() throws ServletException {
        try {
            moderation = new AdminModerationDAO(Database.forServer());
        } catch (Exception error) {
            throw new ServletException("Moderation configuration failed.", error);
        }
    }

    // Loads and displays reviews or reports using the selected filters.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String view = filter(request.getParameter("view"), Set.of("reviews", "reports"), "reviews");
            boolean reviews = view.equals("reviews");
            String search = AdminForms.text(request.getParameter("q"), 100, false);
            String status = filter(request.getParameter("status"), reviews
                    ? Set.of("all", "visible", "removed") : Set.of("all", "pending", "resolved", "dismissed"), "all");
            String target = filter(request.getParameter("target"), Set.of("all", "review", "location"), "all");
            int page = request.getParameter("page") == null ? 1 : AdminForms.id(request.getParameter("page"));
            if (page > 100_000) throw new IllegalArgumentException("Page is out of range.");
            int offset = (page - 1) * 50;
            List<?> rows;
            if (reviews) {
                rows = moderation.reviews(search, status, offset);
            } else {
                rows = moderation.reports(search, status, target, offset);
            }
            request.setAttribute("rows", rows.subList(0, Math.min(rows.size(), 50)));
            request.setAttribute("hasMore", rows.size() > 50);
            request.setAttribute("pageNumber", page);
            request.setAttribute("view", view);
            request.setAttribute("search", search);
            request.setAttribute("status", status);
            request.setAttribute("target", target);
            request.getRequestDispatcher("/WEB-INF/admin-moderation.jsp").forward(request, response);
        } catch (IllegalArgumentException error) {
            HttpSupport.error(response, 400, error.getMessage());
        } catch (SQLException error) {
            getServletContext().log("Moderation data could not be loaded.", error);
            HttpSupport.error(response, 503, "Could not load reviews and reports.");
        }
    }

    // Processes administrator actions such as removing reviews,
    // resolving reports, or dismissing reports.    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Map<String, String> form = HttpSupport.form(request);
            int id = AdminForms.id(form.get("id"));
            String action = form.getOrDefault("action", "");
            int changed;
            if (action.equals("remove")) {
                if (!"yes".equals(form.get("confirmed"))) {
                    throw new IllegalArgumentException("Confirm review removal first.");
                }
                changed = moderation.removeReview(id);
            } else if (action.equals("resolve")) {
                changed = moderation.decideReport(id, UserSession.current(request).userId(), "Resolved");
            } else if (action.equals("dismiss")) {
                changed = moderation.decideReport(id, UserSession.current(request).userId(), "Dismissed");
            } else {
                throw new IllegalArgumentException("Choose a valid moderation action.");
            }
            if (changed == 0) HttpSupport.error(response, 409, "The record is unavailable or has already been processed.");
            else HttpSupport.json(response, 200, "{\"message\":\"Changes saved.\"}");
        } catch (IllegalArgumentException error) {
            HttpSupport.error(response, 400, error.getMessage());
        } catch (SQLException error) {
            getServletContext().log("Moderation update failed.", error);
            HttpSupport.error(response, 503, "Could not save the moderation decision.");
        }
    }
    
    // Validates a filter value and returns the fallback when no value is provided.
    private String filter(String value, Set<String> options, String fallback) {
        if (value == null) return fallback;
        if (!options.contains(value)) throw new IllegalArgumentException("Choose a valid filter.");
        return value;
    }
}
