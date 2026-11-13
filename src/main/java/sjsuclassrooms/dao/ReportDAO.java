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

            // will insert the report entity into the database
            String sql = "INSERT INTO Reports " +
                    "(userID, resolvedByAdminID, classroomId, buildingId, " +
                    "written_report, report_status) " +
                    "VALUES (?, NULL, ?, ?, ?, 'Pending')";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, userId);

                // this makes it so that every report can only be for either a classroom or a building
                if (type.equals("Classroom")) {
                    stmt.setInt(2, locationId);
                    stmt.setNull(3, Types.INTEGER);
                } 
                
                else {
                    stmt.setNull(2, Types.INTEGER);
                    stmt.setInt(3, locationId);
                }

                stmt.setString(4, reportText);
                stmt.executeUpdate();
            }
        }
    }
}
