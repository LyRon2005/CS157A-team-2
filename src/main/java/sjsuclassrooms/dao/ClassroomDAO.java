package sjsuclassrooms.dao;

import sjsuclassrooms.config.Database;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClassroomDAO {
    private final Database database;

    public ClassroomDAO(Database database) {
        this.database = database;
    }

    public record Feature(String name, int quantity) {}
    public record Room(int id, String number, Integer capacity, String type, Integer floor,
                       boolean demo, List<Feature> features) {}
    public record ReviewEntry(String author, String text, String created, Map<String, Integer> ratings) {}

    // Located in: every returned room belongs to Duncan Hall (buildingId = 20).
    public List<Room> listDuncanRooms() throws SQLException {
        return listRooms(20, null);
    }

    public List<Room> listRooms(int buildingId, Integer floor) throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = """
                SELECT classroomId, classroom_num, capacity, classroom_type
                FROM Classrooms
                WHERE buildingId = ? AND is_active = TRUE
                ORDER BY classroom_num, classroomId
                """;
        try (Connection connection = database.connect()) {
            if (!isActiveBuilding(connection, buildingId)) {
                return rooms;
            }

            try (PreparedStatement query = connection.prepareStatement(sql)) {
                query.setInt(1, buildingId);
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        String number = rows.getString("classroom_num");
                        Integer roomFloor = floorFromNumber(number);
                        if (floor != null && !floor.equals(roomFloor)) {
                            continue;
                        }

                        int id = rows.getInt("classroomId");
                        Integer capacity = rows.getObject("capacity", Integer.class);
                        String type = rows.getString("classroom_type");
                        boolean demo = "Demo classroom - historical room number".equals(type);
                        rooms.add(new Room(id, number, capacity, type, roomFloor, demo, new ArrayList<>()));
                    }
                }
            }

            if (!rooms.isEmpty()) {
                addFeatures(connection, rooms);
            }
        }
        return rooms;
    }

    private boolean isActiveBuilding(Connection connection, int buildingId) throws SQLException {
        String sql = "SELECT is_active FROM Building WHERE buildingId = ?";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, buildingId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() && rows.getBoolean("is_active");
            }
        }
    }

    // The first digit is the floor. For example, room 010 is on floor 0.
    private Integer floorFromNumber(String number) {
        if (number.isEmpty()) {
            return null;
        }
        char first = number.charAt(0);
        if (first < '0' || first > '9') {
            return null;
        }
        return first - '0';
    }

    private void addFeatures(Connection connection, List<Room> rooms) throws SQLException {
        // Read the feature names in display order.
        Map<Integer, String> featureNames = new LinkedHashMap<>();
        String catalogSql = "SELECT featureId, feature_name FROM Features ORDER BY feature_name";
        try (Statement query = connection.createStatement();
             ResultSet rows = query.executeQuery(catalogSql)) {
            while (rows.next()) {
                featureNames.put(rows.getInt("featureId"), rows.getString("feature_name"));
            }
        }

        if (featureNames.isEmpty()) {
            return;
        }

        String roomSql = "SELECT featureId, quantity FROM ClassroomFeatures WHERE classroomId = ?";
        try (PreparedStatement query = connection.prepareStatement(roomSql)) {
            for (Room room : rooms) {
                Map<Integer, Integer> quantities = new HashMap<>();
                query.setInt(1, room.id());
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        quantities.put(rows.getInt("featureId"), rows.getInt("quantity"));
                    }
                }
                for (Integer featureId : featureNames.keySet()) {
                    Integer quantity = quantities.get(featureId);
                    if (quantity != null) {
                        room.features().add(new Feature(featureNames.get(featureId), quantity));
                    }
                }
            }
        }
    }

    public List<ReviewEntry> reviews(int classroomId) throws SQLException {
        List<ReviewEntry> reviews = new ArrayList<>();
        String sql = """
                SELECT reviewID, userID, written_review, date_created,
                       wifi_rating, cleanliness_rating, ac_rating
                FROM Reviews
                WHERE removed_at IS NULL
                ORDER BY date_created DESC, reviewID DESC
                """;
        try (Connection connection = database.connect()) {
            if (!isDuncanRoom(connection, classroomId)) {
                return reviews;
            }

            Map<Integer, Map<String, Integer>> roomRatings = readRoomRatings(connection, classroomId);
            if (roomRatings.isEmpty()) {
                return reviews;
            }
            Map<String, String> authorNames = readAuthorNames(connection);

            try (Statement query = connection.createStatement();
                 ResultSet rows = query.executeQuery(sql)) {
                while (rows.next() && reviews.size() < 100) {
                    Map<String, Integer> classroomRatings = roomRatings.get(rows.getInt("reviewID"));
                    String author = authorNames.get(rows.getString("userID"));
                    if (classroomRatings == null || author == null) {
                        continue;
                    }

                    // Keep blank scores as null so they are not shown as zero.
                    Map<String, Integer> ratings = new LinkedHashMap<>();
                    ratings.put("wifi_rating", rows.getObject("wifi_rating", Integer.class));
                    ratings.put("cleanliness_rating", rows.getObject("cleanliness_rating", Integer.class));
                    ratings.put("ac_rating", rows.getObject("ac_rating", Integer.class));
                    ratings.putAll(classroomRatings);

                    String date = rows.getTimestamp("date_created").toLocalDateTime() + "Z";
                    reviews.add(new ReviewEntry(author, rows.getString("written_review"), date, ratings));
                }
            }
        }
        return reviews;
    }

    private boolean isDuncanRoom(Connection connection, int classroomId) throws SQLException {
        String sql = "SELECT buildingId FROM Classrooms WHERE classroomId = ?";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, classroomId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() && rows.getInt("buildingId") == 20;
            }
        }
    }

    private Map<Integer, Map<String, Integer>> readRoomRatings(Connection connection, int classroomId)
            throws SQLException {
        String sql = """
                SELECT reviewID, desk_space_rating, seating_comfort_rating,
                       spaciousness_rating, lighting_rating, technology_rating
                FROM ClassroomReviews
                WHERE classroomId = ?
                """;
        Map<Integer, Map<String, Integer>> result = new HashMap<>();
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, classroomId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Map<String, Integer> ratings = new LinkedHashMap<>();
                    ratings.put("desk_space_rating", rows.getObject("desk_space_rating", Integer.class));
                    ratings.put("seating_comfort_rating", rows.getObject("seating_comfort_rating", Integer.class));
                    ratings.put("spaciousness_rating", rows.getObject("spaciousness_rating", Integer.class));
                    ratings.put("lighting_rating", rows.getObject("lighting_rating", Integer.class));
                    ratings.put("technology_rating", rows.getObject("technology_rating", Integer.class));
                    result.put(rows.getInt("reviewID"), ratings);
                }
            }
        }
        return result;
    }

    private Map<String, String> readAuthorNames(Connection connection) throws SQLException {
        Map<String, String> names = new HashMap<>();
        String sql = "SELECT userID, first_name FROM Users";
        try (Statement query = connection.createStatement();
             ResultSet rows = query.executeQuery(sql)) {
            while (rows.next()) {
                names.put(rows.getString("userID"), rows.getString("first_name"));
            }
        }
        return names;
    }
}
