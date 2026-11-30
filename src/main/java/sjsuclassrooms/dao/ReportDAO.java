package sjsuclassrooms.dao;

import java.sql.*;
import sjsuclassrooms.config.Database;

public class ReportDAO {

    private Database database;

    public ReportDAO(Database database) {
        this.database = database;
    }

    public void submitReport(String userId, String type, int locationId, String reportText) throws SQLException {

        try (Connection conn = database.connect()) {

        	// will check if the classroom/building exists within the database
            String checkSQL;

            if (type.equals("Classroom")) {
                checkSQL = "SELECT classroomId FROM Classrooms WHERE classroomId = ?";
            } 
            
            else {
                checkSQL = "SELECT buildingId FROM Building WHERE buildingId = ?";
            }

            try (PreparedStatement check = conn.prepareStatement(checkSQL)) {
                check.setInt(1, locationId);

                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Location not found.");
                    }
                }
            }

            int reportId;
            try (PreparedStatement next = conn.prepareStatement("SELECT COALESCE(MAX(reportId), 0) + 1 FROM Reports");
                 ResultSet rs = next.executeQuery()) {
                rs.next();
                reportId = rs.getInt(1);
            }

            // reportId is required by the team schema.
            String sql = "INSERT INTO Reports " +
                    "(reportId, userID, resolvedByAdminID, classroomId, buildingId, " +
                    "written_report, report_status) " +
                    "VALUES (?, ?, NULL, ?, ?, ?, 'Pending')";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, reportId);
                stmt.setString(2, userId);

                // this makes it so that every report can only be for either a classroom or a building
                if (type.equals("Classroom")) {
                    stmt.setInt(3, locationId);
                    stmt.setNull(4, Types.INTEGER);
                } 
                
                else {
                    stmt.setNull(3, Types.INTEGER);
                    stmt.setInt(4, locationId);
                }

                stmt.setString(5, reportText);
                stmt.executeUpdate();
            }
        }
    }
}
