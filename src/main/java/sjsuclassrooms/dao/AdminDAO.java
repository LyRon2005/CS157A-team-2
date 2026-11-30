package sjsuclassrooms.dao;

import sjsuclassrooms.config.Database;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class AdminDAO {
    public record ReportRow(int id, String reporter, String location, String text, String status, String resolvedBy) {}
    private final Database database;
    public AdminDAO(Database database) { this.database = database; }

    public boolean isAdministrator(String userId) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(
                "SELECT 1 FROM Administrators WHERE userID=?")) {
            s.setString(1, userId);
            try (ResultSet r = s.executeQuery()) { return r.next(); }
        }
    }

    public List<ReportRow> reports() throws SQLException {
        List<ReportRow> rows = new ArrayList<>();
        String sql = "SELECT r.reportId, r.userID, "
                + "CASE WHEN r.buildingId IS NOT NULL THEN CONCAT('Building: ', COALESCE(b.building_name, r.buildingId)) "
                + "ELSE CONCAT('Classroom: ', COALESCE(c.classroom_num, r.classroomId)) END, "
                + "r.written_report, r.report_status, r.resolvedByAdminID "
                + "FROM Reports r LEFT JOIN Users u ON u.userID=r.userID "
                + "LEFT JOIN Building b ON b.buildingId=r.buildingId "
                + "LEFT JOIN Classrooms c ON c.classroomId=r.classroomId "
                + "ORDER BY r.reportId DESC";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql); ResultSet r = s.executeQuery()) {
            while (r.next()) rows.add(new ReportRow(r.getInt(1), r.getString(2), r.getString(3), r.getString(4), r.getString(5), r.getString(6)));
        }
        return rows;
    }

    public boolean resolve(int reportId, String adminId) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(
                "UPDATE Reports SET report_status='Resolved', resolvedByAdminID=? WHERE reportId=? AND report_status<>'Resolved'")) {
            s.setString(1, adminId); s.setInt(2, reportId);
            return s.executeUpdate() > 0;
        }
    }
}
