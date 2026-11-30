package sjsuclassrooms.config;

// Run this file once to create the database and the Users table.
// Run it from the project folder. Existing tables and accounts are kept.

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public final class CreateTables {
    public static void main(String[] args) throws Exception {
        // Read the local MySQL settings. Do not put a password in this source file.
        Database database = Database.load(Path.of(""));
        // Connect to the server first because the application database may not exist yet.
        try (Connection c = database.connectServer(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database.name() + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
        // Now select the database and run the Users table script. Resources close automatically.
        try (Connection c = database.connect(); Statement s = c.createStatement()) {
            runSqlFile(s, Path.of("database/001_users.sql"));
            runSqlFile(s, Path.of("database/002_locations.sql"));
            runSqlFile(s, Path.of("database/002_buildingData.sql"));
            runSqlFile(s, Path.of("database/003_reviews.sql"));
            runSqlFile(s, Path.of("database/004_admin_reports.sql"));
        }
        System.out.println("Database " + database.name() + " and Users table are ready. Existing data was preserved.");
    }

    private static void runSqlFile(Statement statement, Path path) throws Exception {
        for (String sql : Files.readString(path).split(";")) {
            if (!sql.isBlank()) statement.executeUpdate(sql);
        }
    }
}
