package sjsuclassrooms.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.AdminLocationDAO;

@WebServlet("/admin/locations")
public final class AdminLocationServlet extends HttpServlet {
    private AdminLocationDAO locations;

    @Override
    public void init() throws ServletException {
        try {
            locations = new AdminLocationDAO(Database.forServer());
        } catch (Exception error) {
            throw new ServletException("Location configuration failed.", error);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String search = AdminForms.text(request.getParameter("q"), 100, false);
            String filter = request.getParameter("building");
            Integer building = filter == null || filter.isBlank() ? null : AdminForms.id(filter);
            List<AdminLocationDAO.Building> allBuildings = locations.buildings();
            List<AdminLocationDAO.Building> matchingBuildings = new ArrayList<>();
            String match = search.toLowerCase(Locale.ROOT);
            for (AdminLocationDAO.Building row : allBuildings) {
                String name = row.name().toLowerCase(Locale.ROOT);
                String id = Integer.toString(row.id());
                if (name.contains(match) || id.contains(match)) {
                    matchingBuildings.add(row);
                }
            }
            request.setAttribute("allBuildings", allBuildings);
            request.setAttribute("buildings", matchingBuildings);
            request.setAttribute("classrooms", locations.classrooms(building, search));
            request.setAttribute("search", search);
            request.setAttribute("buildingFilter", building);

            String featureTarget = request.getParameter("features");
            if (featureTarget != null) {
                boolean classroom = classroom(featureTarget);
                int id = AdminForms.id(request.getParameter("location"));
                request.setAttribute("featureTarget", featureTarget);
                request.setAttribute("featureLocation", id);
                request.setAttribute("features", locations.features(classroom, id));
            }
            request.getRequestDispatcher("/WEB-INF/admin-locations.jsp").forward(request, response);
        } catch (IllegalArgumentException error) {
            HttpSupport.error(response, 400, error.getMessage());
        } catch (SQLException error) {
            getServletContext().log("Could not load locations.", error);
            HttpSupport.error(response, 503, "Could not load locations.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Map<String, String> form = HttpSupport.form(request);
            boolean classroom = classroom(form.get("target"));
            int id = AdminForms.id(form.get("id"));
            String action = form.getOrDefault("action", "");
            if (("delete".equals(action) || "remove-feature".equals(action)) && !"yes".equals(form.get("confirmed"))) {
                throw new IllegalArgumentException("Confirm the deletion first.");
            }
            int changed;
            if (action.equals("add") || action.equals("update")) {
                boolean add = action.equals("add");
                if (classroom) {
                    String number = AdminForms.text(form.get("number"), 20, true);
                    String capacityText = form.getOrDefault("capacity", "").strip();
                    Integer capacity = null;
                    if (!capacityText.isEmpty()) {
                        capacity = AdminForms.id(capacityText);
                    }
                    String type = AdminForms.text(form.get("type"), 100, false);
                    if (type.isEmpty()) {
                        type = null;
                    }
                    int buildingId = AdminForms.id(form.get("buildingId"));
                    changed = locations.saveClassroom(add, id, number, capacity, type, buildingId);
                } else {
                    String name = AdminForms.text(form.get("name"), 100, true);
                    changed = locations.saveBuilding(add, id, name);
                }
            } else if (action.equals("deactivate") || action.equals("reactivate")) {
                changed = locations.setActive(classroom, id, action.equals("reactivate"));
            } else if (action.equals("delete")) {
                changed = locations.delete(classroom, id);
            } else if (action.equals("save-feature") || action.equals("remove-feature")) {
                int featureId = AdminForms.id(form.get("featureId"));
                Integer quantity = null;
                if (action.equals("save-feature")) {
                    quantity = AdminForms.id(form.get("quantity"));
                }
                changed = locations.saveFeature(classroom, id, featureId, quantity);
            } else {
                throw new IllegalArgumentException("Choose a valid action.");
            }
            if (changed == 0) HttpSupport.error(response, 404, "No matching record or eligible feature.");
            else HttpSupport.json(response, 200, "{\"message\":\"Changes saved.\"}");
        } catch (IllegalArgumentException error) {
            HttpSupport.error(response, 400, error.getMessage());
        } catch (SQLIntegrityConstraintViolationException error) {
            String message = switch (error.getErrorCode()) {
                case 1062 -> "That ID, building name, or room number already exists.";
                case 1451 -> "This location has dependent records. Deactivate it to keep those records.";
                case 1452 -> "The selected building or location no longer exists.";
                default -> "The change conflicts with an existing record.";
            };
            HttpSupport.error(response, 409, message);
        } catch (SQLException error) {
            getServletContext().log("Could not save location.", error);
            HttpSupport.error(response, 503, "Could not save the location.");
        }
    }

    private boolean classroom(String target) {
        if ("classroom".equals(target)) return true;
        if ("building".equals(target)) return false;
        throw new IllegalArgumentException("Choose a building or classroom.");
    }
}
