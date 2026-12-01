package sjsuclassrooms.dao;

import java.sql.*;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import sjsuclassrooms.config.Database;

public final class AdminModerationDAO {
    public record Review(int id, String building, String classroom, String userId, String name,
                         String email, String text, String created, boolean removed) {}
    public record Report(int id, Integer reviewId, String building, String classroom, String author,
                         String reviewText, boolean removed, String reporter, String reporterId,
                         String reason, String status, String resolvedBy) {}

    private record Room(String number, int buildingId) {}
    private record Person(String firstName, String lastName, String email) {}
    private record ReviewRow(String userId, String text, String created, boolean removed) {}

    private final Database database;

    public AdminModerationDAO(Database database) {
        this.database = database;
    }

    public List<Review> reviews(String search, String status, int offset) throws SQLException {
        List<Review> result = new ArrayList<>();
        String searchText = searchText(search);

        try (Connection connection = database.connect()) {
            // Read the tables separately and use their IDs to match the rows.
            Map<Integer, String> buildingNames = readBuildings(connection);
            Map<Integer, Room> rooms = readRooms(connection);
            Map<String, Person> users = readUsers(connection);
            Map<Integer, Integer> reviewRooms = readReviewRooms(connection);
            Map<Integer, ReviewRow> reviews = readReviews(connection);

            int matches = 0;
            for (Map.Entry<Integer, ReviewRow> entry : reviews.entrySet()) {
                int id = entry.getKey();
                ReviewRow review = entry.getValue();
                Room room = rooms.get(reviewRooms.get(id));
                Person author = users.get(review.userId());
                if (room == null || author == null) {
                    continue;
                }
                if ((status.equals("visible") && review.removed())
                        || (status.equals("removed") && !review.removed())) {
                    continue;
                }

                String building = buildingNames.get(room.buildingId());
                if (!matchesSearch(searchText, id, building, room.number(), review.userId(),
                        author.firstName(), author.lastName(), author.email(), review.text())) {
                    continue;
                }

                matches++;
                if (matches <= offset) {
                    continue;
                }
                result.add(new Review(id, building, room.number(), review.userId(),
                        fullName(author), author.email(), review.text(), review.created(), review.removed()));
                if (result.size() == 51) {
                    break;
                }
            }
        }
        return result;
    }

    public List<Report> reports(String search, String status, String target, int offset) throws SQLException {
        String sql = """
                SELECT reportId, classroomReviewId, classroomId, buildingId, userID,
                       written_report, report_status, resolvedByAdminID
                FROM Reports
                ORDER BY reportId DESC
                """;
        List<Report> result = new ArrayList<>();
        String searchText = searchText(search);
        try (Connection connection = database.connect()) {
            Map<Integer, String> buildingNames = readBuildings(connection);
            Map<Integer, Room> rooms = readRooms(connection);
            Map<String, Person> users = readUsers(connection);
            Map<Integer, Integer> reviewRooms = readReviewRooms(connection);
            Map<Integer, ReviewRow> reviews = readReviews(connection);

            int matches = 0;
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery(sql)) {
                while (rows.next()) {
                    String reportStatus = rows.getString("report_status");
                    if (!status.equals("all") && !status.equalsIgnoreCase(reportStatus)) {
                        continue;
                    }

                    Integer reviewId = rows.getObject("classroomReviewId", Integer.class);
                    if ((target.equals("review") && reviewId == null)
                            || (target.equals("location") && reviewId != null)) {
                        continue;
                    }

                    int reportId = rows.getInt("reportId");
                    String reporterId = rows.getString("userID");
                    Person reporter = users.get(reporterId);
                    if (reporter == null) {
                        continue;
                    }

                    // A review report gets its classroom from the review.
                    Integer roomId = rows.getObject("classroomId", Integer.class);
                    if (reviewId != null) {
                        roomId = reviewRooms.get(reviewId);
                    }
                    Room room = rooms.get(roomId);
                    String classroom = null;
                    Integer buildingId = rows.getObject("buildingId", Integer.class);
                    if (room != null) {
                        classroom = room.number();
                        buildingId = room.buildingId();
                    }
                    String building = buildingNames.get(buildingId);

                    ReviewRow review = reviews.get(reviewId);
                    String authorId = null;
                    String reviewText = null;
                    boolean removed = false;
                    if (review != null) {
                        authorId = review.userId();
                        reviewText = review.text();
                        removed = review.removed();
                    }
                    Person author = users.get(authorId);
                    String authorFirstName = author == null ? null : author.firstName();
                    String authorLastName = author == null ? null : author.lastName();
                    String reason = rows.getString("written_report");

                    if (!matchesSearch(searchText, reportId, reviewId, building, classroom, reporterId,
                            reporter.firstName(), reporter.lastName(), authorId, authorFirstName,
                            authorLastName, reason, reviewText)) {
                        continue;
                    }

                    matches++;
                    if (matches <= offset) {
                        continue;
                    }
                    String authorName = "";
                    if (author != null) {
                        authorName = fullName(author) + " " + authorId;
                    }
                    result.add(new Report(reportId, reviewId, building, classroom, authorName,
                            reviewText, removed, fullName(reporter), reporterId, reason,
                            reportStatus, rows.getString("resolvedByAdminID")));
                    if (result.size() == 51) {
                        break;
                    }
                }
            }
        }
        return result;
    }

    private Map<Integer, String> readBuildings(Connection connection) throws SQLException {
        Map<Integer, String> buildings = new HashMap<>();
        String sql = "SELECT buildingId, building_name FROM Building";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                buildings.put(rows.getInt("buildingId"), rows.getString("building_name"));
            }
        }
        return buildings;
    }

    private Map<Integer, Room> readRooms(Connection connection) throws SQLException {
        Map<Integer, Room> rooms = new HashMap<>();
        String sql = "SELECT classroomId, classroom_num, buildingId FROM Classrooms";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                Room room = new Room(rows.getString("classroom_num"), rows.getInt("buildingId"));
                rooms.put(rows.getInt("classroomId"), room);
            }
        }
        return rooms;
    }

    private Map<String, Person> readUsers(Connection connection) throws SQLException {
        Map<String, Person> users = new HashMap<>();
        String sql = "SELECT userID, first_name, last_name, sjsu_email FROM Users";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                Person person = new Person(rows.getString("first_name"), rows.getString("last_name"),
                        rows.getString("sjsu_email"));
                users.put(rows.getString("userID"), person);
            }
        }
        return users;
    }

    private Map<Integer, Integer> readReviewRooms(Connection connection) throws SQLException {
        Map<Integer, Integer> reviewRooms = new HashMap<>();
        String sql = "SELECT reviewID, classroomId FROM ClassroomReviews";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                reviewRooms.put(rows.getInt("reviewID"), rows.getInt("classroomId"));
            }
        }
        return reviewRooms;
    }

    private Map<Integer, ReviewRow> readReviews(Connection connection) throws SQLException {
        // LinkedHashMap keeps the newest reviews first.
        Map<Integer, ReviewRow> reviews = new LinkedHashMap<>();
        String sql = """
                SELECT reviewID, userID, written_review, date_created, removed_at
                FROM Reviews
                ORDER BY date_created DESC, reviewID DESC
                """;
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                ReviewRow review = new ReviewRow(rows.getString("userID"), rows.getString("written_review"),
                        rows.getString("date_created"), rows.getTimestamp("removed_at") != null);
                reviews.put(rows.getInt("reviewID"), review);
            }
        }
        return reviews;
    }

    private String fullName(Person person) {
        return person.firstName() + " " + person.lastName();
    }

    // Search across the text that appears on the page, ignoring case and accents.
    private boolean matchesSearch(String search, Object... fields) {
        if (search.isEmpty()) {
            return true;
        }
        StringBuilder text = new StringBuilder();
        for (Object field : fields) {
            if (field != null) {
                if (text.length() > 0) {
                    text.append(' ');
                }
                text.append(field);
            }
        }
        return searchText(text.toString()).contains(search);
    }

    private String searchText(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    // Only classroom reviews can be removed from this admin page.
    public int removeReview(int id) throws SQLException {
        String sql = """
                UPDATE Reviews
                SET removed_at = UTC_TIMESTAMP()
                WHERE reviewID = ? AND removed_at IS NULL
                  AND reviewID IN (SELECT reviewID FROM ClassroomReviews)
                """;
        try (Connection connection = database.connect(); PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, id);
            return query.executeUpdate();
        }
    }

    // Save a decision only if nobody has processed this report yet.
    public int decideReport(int id, String admin, String status) throws SQLException {
        String sql = """
                UPDATE Reports
                SET report_status = ?, resolvedByAdminID = ?
                WHERE reportId = ? AND LOWER(report_status) = 'pending'
                """;
        try (Connection connection = database.connect(); PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, status);
            query.setString(2, admin);
            query.setInt(3, id);
            return query.executeUpdate();
        }
    }
}
