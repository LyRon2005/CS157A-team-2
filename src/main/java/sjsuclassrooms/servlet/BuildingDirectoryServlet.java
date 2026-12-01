package sjsuclassrooms.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.StringJoiner;
import sjsuclassrooms.config.Database;

@WebServlet("/api/buildings")
public final class BuildingDirectoryServlet extends HttpServlet {
    private Database database;

    @Override
    public void init() throws ServletException {
        try {
            database = Database.forServer();
        } catch (Exception error) {
            throw new ServletException("Building directory configuration failed.", error);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String sql = """
                SELECT buildingId, building_name FROM Building
                WHERE is_active
                ORDER BY building_name, buildingId
                """;
        try (Connection connection = database.connect();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet rows = query.executeQuery()) {
            StringJoiner buildings = new StringJoiner(",", "{\"buildings\":[", "]}");
            while (rows.next()) {
                buildings.add("{\"databaseId\":" + rows.getInt(1) + ",\"name\":"
                        + HttpSupport.quote(rows.getString(2)) + "}");
            }
            HttpSupport.json(response, 200, buildings.toString());
        } catch (SQLException error) {
            getServletContext().log("Building directory query failed.", error);
            HttpSupport.error(response, 503, "Building search is temporarily unavailable.");
        }
    }
}
