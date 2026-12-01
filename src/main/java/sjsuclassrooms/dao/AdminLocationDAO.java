package sjsuclassrooms.dao;

import java.sql.*;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import sjsuclassrooms.config.Database;

public final class AdminLocationDAO {
    private final Database database;
    
    // stores the building, classroom and features information
    public record Building(int id, String name, boolean active) {}
    public record Classroom(int id, String number, Integer capacity, String type, int buildingId, String building, boolean active) {}
    public record Feature(int id, String name, Integer quantity) {}

    public AdminLocationDAO(Database database) {
        this.database = database;
    }

    // checks if the user logging in is an administrator from the database
    public boolean isAdmin(String userId) throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement query = connection.prepareStatement("SELECT 1 FROM Administrators WHERE userID = ?")) {
            query.setString(1, userId);
            
            // returns true if the logged in user is an administrator
            try (ResultSet rows = query.executeQuery()) { 
            	return rows.next(); }
        }
    }

    // retrieves the building data
    public List<Building> buildings() throws SQLException {
        List<Building> result = new ArrayList<>();
        
        try (Connection connection = database.connect();
             PreparedStatement query = connection.prepareStatement("SELECT buildingId, building_name, is_active FROM Building ORDER BY building_name");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) result.add(new Building(rows.getInt(1), rows.getString(2), rows.getBoolean(3)));
        }
        
        return result;
    }

    // retrieves the classroom data
    public List<Classroom> classrooms(Integer building, String search) throws SQLException {
        List<Building> allBuildings = buildings();
        List<Classroom> result = new ArrayList<>();
        String searchText = searchableText(search);
        String sql = """
                SELECT classroomId, classroom_num, capacity, classroom_type, is_active
                FROM Classrooms
                WHERE buildingId = ?
                ORDER BY classroom_num, classroomId
                """;

        try (Connection connection = database.connect();
             PreparedStatement query = connection.prepareStatement(sql)) {
            for (Building currentBuilding : allBuildings) {
                int buildingId = currentBuilding.id();
                
                if (building != null && building != buildingId) {
                    continue;
                }

                String buildingName = currentBuilding.name();
                boolean buildingMatches = searchableText(buildingName).contains(searchText);
                query.setInt(1, buildingId);
                
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        int roomId = rows.getInt("classroomId");
                        String classroomNum = rows.getString("classroom_num");
                        boolean classroomroomMatches = searchableText(classroomNum).contains(searchText) || Integer.toString(roomId).contains(searchText);
                        if (buildingMatches || classroomroomMatches) {
                            result.add(new Classroom(roomId, classroomNum, rows.getObject("capacity", Integer.class), rows.getString("classroom_type"), buildingId, buildingName, rows.getBoolean("is_active")));
                        }
                    }
                }

            }
        }
        return result;
    }

    private String searchableText(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    // adds/updates building
    public int saveBuilding(boolean add, int id, String name) throws SQLException {
        if (add) {
            // creates a new building
            return change("INSERT INTO Building (buildingId, building_name) VALUES (?, ?)", id, name);
        }

        // updates existing building
        return change("UPDATE Building SET building_name = ? WHERE buildingId = ?", name, id);
    }

    // adds/updates classroom
    public int saveClassroom(boolean add, int id, String number, Integer capacity, String type,
                             int building) throws SQLException {
        if (add) {
            // will add a new classroom
            String sql = """
                    INSERT INTO Classrooms (classroomId, classroom_num, capacity, classroom_type, buildingId)
                    VALUES (?, ?, ?, ?, ?)
                    """;
            return change(sql, id, number, capacity, type, building);
        }
        // updates existing classroom
        String sql = """
                UPDATE Classrooms
                SET classroom_num = ?, capacity = ?, classroom_type = ?, buildingId = ?
                WHERE classroomId = ?
                """;
        return change(sql, number, capacity, type, building, id);
    }

    // changes the status of the building/classroom
    public int setActive(boolean classroom, int id, boolean active) throws SQLException {
    	if (classroom) {
            return change("UPDATE Classrooms SET is_active = ? WHERE classroomId = ?", active, id);
        }
        
        return change("UPDATE Building SET is_active = ? WHERE buildingId = ?", active, id);
    }

    public int delete(boolean classroom, int id) throws SQLException {
        if (classroom) {
            return change("DELETE FROM Classrooms WHERE classroomId = ?", id);
        }
        return change("DELETE FROM Building WHERE buildingId = ?", id);
    }

    public List<Feature> features(boolean classroom, int location) throws SQLException {
        String table = classroom ? "ClassroomFeatures" : "BuildingFeatures";
        String idColumn = classroom ? "classroomId" : "buildingId";

        Map<Integer, Integer> assigned = new HashMap<>();
        List<Feature> result = new ArrayList<>();
        try (Connection connection = database.connect()) {
            String assignedSql = "SELECT featureId, quantity FROM " + table + " WHERE " + idColumn + " = ?";
            try (PreparedStatement query = connection.prepareStatement(assignedSql)) {
                query.setInt(1, location);
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        assigned.put(rows.getInt("featureId"), rows.getInt("quantity"));
                    }
                }
            }

            // showcases the features 
            String catalogSql = "SELECT featureId, feature_name, feature_scope FROM Features ORDER BY feature_name";
            try (PreparedStatement query = connection.prepareStatement(catalogSql);
                 ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    int featureId = rows.getInt("featureId");
                    Integer quantity = assigned.get(featureId);
                    if (quantity != null || allowedForLocation(classroom, rows.getString("feature_scope"))) {
                        result.add(new Feature(featureId, rows.getString("feature_name"), quantity));
                    }
                }
            }
        }
        return result;
    }

    public int saveFeature(boolean classroom, int location, int feature, Integer quantity) throws SQLException {
        String table = classroom ? "ClassroomFeatures" : "BuildingFeatures";
        String idColumn = classroom ? "classroomId" : "buildingId";
        String locationTable = classroom ? "Classrooms" : "Building";
        String assignment = " WHERE " + idColumn + " = ? AND featureId = ?";

        if (quantity == null) {
            return change("DELETE FROM " + table + assignment, location, feature);
        }

        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                // prevents two+ administrators from doing the same actions
                String lockSql = "SELECT " + idColumn + " FROM " + locationTable
                        + " WHERE " + idColumn + " = ? FOR UPDATE";
                try (PreparedStatement query = connection.prepareStatement(lockSql)) {
                    query.setInt(1, location);
                    query.executeQuery().close();
                }

                // checks if the feature is already exist 
                boolean alreadyAssigned;
                try (PreparedStatement query = connection.prepareStatement("SELECT featureId FROM " + table + assignment + " FOR UPDATE")) {
                    query.setInt(1, location);
                    query.setInt(2, feature);
                    try (ResultSet rows = query.executeQuery()) {
                        alreadyAssigned = rows.next();
                    }
                }

                int changed = 0;
                if (alreadyAssigned) {
                    changed = change(connection, "UPDATE " + table + " SET quantity = ?" + assignment,
                            quantity, location, feature);
                } else if (canAddFeature(connection, classroom, feature)) {
                    String insertSql = "INSERT INTO " + table + " (" + idColumn
                            + ", featureId, quantity) VALUES (?, ?, ?)";
                    changed = change(connection, insertSql, location, feature, quantity);
                }
                connection.commit();
                return changed;
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    private boolean canAddFeature(Connection connection, boolean classroom, int feature) throws SQLException {
        String sql = "SELECT feature_scope FROM Features WHERE featureId = ? FOR UPDATE";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, feature);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() && allowedForLocation(classroom, rows.getString("feature_scope"));
            }
        }
    }

    private boolean allowedForLocation(boolean classroom, String scope) {
        String locationType = classroom ? "classroom" : "building";
        return locationType.equalsIgnoreCase(scope)
                || "both".equalsIgnoreCase(scope)
                || "unspecified".equalsIgnoreCase(scope);
    }


    private int change(String sql, Object... values) throws SQLException {
        try (Connection connection = database.connect()) {
            return change(connection, sql, values);
        }
    }

    private int change(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                query.setObject(i + 1, values[i]);
            }
            return query.executeUpdate();
        }
    }
}
