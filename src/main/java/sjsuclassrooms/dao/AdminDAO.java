package sjsuclassrooms.dao;

import sjsuclassrooms.config.Database;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class AdminDAO {
    public record ReviewRow(int id, String building, String userId, String text, Timestamp created) {}
    public record ReportRow(long id, int reviewId, String reporter, String reason, String status, Timestamp created, String reviewText) {}
    public record BuildingRow(int id, String name) {}
    private final Database database;
    public AdminDAO(Database database) { this.database = database; }

    public List<ReviewRow> reviews() throws SQLException {
        List<ReviewRow> rows = new ArrayList<>();
        String sql = "SELECT r.Review_Id, b.Building_name, r.UserId, r.written_review, r.date_created "
                + "FROM Reviews r JOIN BuildingReview br ON br.Review_Id=r.Review_Id "
                + "JOIN Building b ON b.Building_ID=br.Building_ID ORDER BY r.date_created DESC";
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement(sql); ResultSet rs=s.executeQuery()) {
            while (rs.next()) rows.add(new ReviewRow(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getTimestamp(5)));
        }
        return rows;
    }

    public List<ReportRow> reports() throws SQLException {
        List<ReportRow> rows = new ArrayList<>();
        String sql = "SELECT p.Report_Id,p.Review_Id,p.Reporter_UserId,p.Reason,p.Status,p.Created_At,r.written_review "
                + "FROM Reports p LEFT JOIN Reviews r ON r.Review_Id=p.Review_Id ORDER BY p.Created_At DESC";
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement(sql); ResultSet rs=s.executeQuery()) {
            while (rs.next()) rows.add(new ReportRow(rs.getLong(1),rs.getInt(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getTimestamp(6),rs.getString(7)));
        }
        return rows;
    }

    public List<BuildingRow> buildings() throws SQLException {
        List<BuildingRow> rows = new ArrayList<>();
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement("SELECT Building_ID,Building_name FROM Building ORDER BY Building_name"); ResultSet rs=s.executeQuery()) {
            while (rs.next()) rows.add(new BuildingRow(rs.getInt(1),rs.getString(2)));
        }
        return rows;
    }

    public void saveBuilding(Integer id, String name) throws SQLException {
        if (id == null) {
            try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement("SELECT COALESCE(MAX(Building_ID),0)+1 FROM Building")) {
                try (ResultSet rs=s.executeQuery()) { rs.next(); id=rs.getInt(1); }
            }
        }
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement(
                "INSERT INTO Building(Building_ID,Building_name) VALUES(?,?) ON DUPLICATE KEY UPDATE Building_name=VALUES(Building_name)")) {
            s.setInt(1,id); s.setString(2,name); s.executeUpdate();
        }
    }

    public void deleteBuilding(int id) throws SQLException {
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement("DELETE FROM Building WHERE Building_ID=?")) {
            s.setInt(1,id); s.executeUpdate();
        }
    }

    public void deleteReview(int id) throws SQLException {
        try (Connection c=database.connect()) {
            c.setAutoCommit(false);
            try {
                for (String sql : new String[]{"DELETE FROM Reports WHERE Review_Id=?","DELETE FROM BuildingReview WHERE Review_Id=?","DELETE FROM ClassroomReview WHERE Review_Id=?","DELETE FROM Reviews WHERE Review_Id=?"}) {
                    try (PreparedStatement s=c.prepareStatement(sql)) { s.setInt(1,id); s.executeUpdate(); }
                }
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    public void resolveReport(long id, String adminId) throws SQLException {
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement("UPDATE Reports SET Status='RESOLVED',Resolved_By=?,Resolved_At=UTC_TIMESTAMP() WHERE Report_Id=?")) {
            s.setString(1,adminId); s.setLong(2,id); s.executeUpdate();
        }
    }

    public void createReport(int reviewId, String reporter, String reason) throws SQLException {
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement("INSERT INTO Reports(Review_Id,Reporter_UserId,Reason,Created_At) VALUES(?,?,?,UTC_TIMESTAMP())")) {
            s.setInt(1,reviewId); s.setString(2,reporter); s.setString(3,reason); s.executeUpdate();
        }
    }
}
