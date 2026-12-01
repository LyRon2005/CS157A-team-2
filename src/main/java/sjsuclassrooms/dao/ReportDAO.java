package sjsuclassrooms.dao;

import java.sql.*;
import sjsuclassrooms.config.Database;

public final class ReportDAO {
    public enum Target {
        Building("buildingId", "SELECT 1 FROM Building WHERE buildingId = ?"),
        Classroom("classroomId", "SELECT 1 FROM Classrooms WHERE classroomId = ?"),
        Review("classroomReviewId", """
                SELECT 1 FROM Reviews r JOIN ClassroomReviews cr ON cr.reviewID = r.reviewID
                WHERE r.reviewID = ? AND r.removed_at IS NULL FOR UPDATE
                """);

        final String column;
        final String lookup;

        Target(String column, String lookup) {
            this.column = column;
            this.lookup = lookup;
        }
    }

    private final Database database;

    public ReportDAO(Database database) {
        this.database = database;
    }

    public void submitReport(String userId, Target target, int id, String reason) throws SQLException {
        // Verify the target exists, then create a pending report.
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement query = connection.prepareStatement(target.lookup)) {
                    query.setInt(1, id);
                    try (ResultSet rows = query.executeQuery()) {
                        if (!rows.next()) throw new IllegalArgumentException("That report target is unavailable.");
                    }
                }
                String sql = "INSERT INTO Reports (userID, " + target.column
                        + ", written_report, report_status) VALUES (?, ?, ?, 'Pending')";
                try (PreparedStatement insert = connection.prepareStatement(sql)) {
                    insert.setString(1, userId);
                    insert.setInt(2, id);
                    insert.setString(3, reason);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }
}
