package sjsuclassrooms.config;

// Run from the project folder. Setup keeps existing accounts and reviews.

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class CreateTables {
    public static void main(String[] args) throws Exception {
        // Read the local MySQL settings. Do not put a password in this source file.
        Database database = Database.load(Path.of(""));
        if (args.length == 1 && "--administration-only".equals(args[0])) {
            try (Connection c = database.connect(); Statement s = c.createStatement()) {
                applyAdministration(s);
            }
            System.out.println("Administration schema is ready in " + database.name() + ".");
            return;
        }
        if (args.length != 0) throw new IllegalArgumentException("Use --administration-only to upgrade an existing database.");
        // Connect to the server first because the application database may not exist yet.
        try (Connection c = database.connectServer(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database.name() + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
        // Create parent tables before tables that reference them.
        try (Connection c = database.connect(); Statement s = c.createStatement()) {
            SchemaMigration.migrate(c);
            runSqlFile(s, "database/001_users.sql");
            runSqlFile(s, "database/002_locations.sql");
            boolean firstLocationSetup = !constraintExists(c, "Building", "uq_building_name");
            if (firstLocationSetup) runSqlFile(s, "database/002_buildingData.sql");
            runSqlFile(s, "database/003_reviews.sql");
            runSqlFile(s, "database/004_review_ratings.sql");
            runSqlFile(s, "database/005_features.sql");
            runSqlFile(s, "database/006_courses_administration.sql");
            if (firstLocationSetup) runSqlFile(s, "database/007_duncan_classrooms.sql");
            applyAdministration(s);
            // Older review tables used IDs chosen by Java. Keep rows and let MySQL assign new IDs.
            try (var columns = c.getMetaData().getColumns(database.name(), null, "%", "reviewID")) {
                boolean upgrade = false;
                while (columns.next()) {
                    if ("Reviews".equalsIgnoreCase(columns.getString("TABLE_NAME"))
                            && !"YES".equals(columns.getString("IS_AUTOINCREMENT"))) upgrade = true;
                }
                if (upgrade) {
                    s.execute("SET FOREIGN_KEY_CHECKS=0");
                    try { s.executeUpdate("ALTER TABLE Reviews MODIFY reviewID INT NOT NULL AUTO_INCREMENT"); }
                    finally { s.execute("SET FOREIGN_KEY_CHECKS=1"); }
                }
            }
        }
        System.out.println("Database " + database.name() + ": user, location and review tables are ready.");
    }

    private static void applyAdministration(Statement statement) throws Exception {
        runSqlFile(statement, "database/008_administration.sql");
        runSqlFile(statement, "database/009_remove_building_classification.sql");
    }

    // For our simple SQL files only: no procedures or semicolons inside text values.
    private static void runSqlFile(Statement statement, String file) throws Exception {
        String sql = Files.readString(Path.of(file));
        // Remove comment lines before splitting the SQL statements.
        sql = sql.replaceAll("(?m)^[\\t ]*--[^\\r\\n]*", "");
        for (String part : sql.split(";")) {
            String command = part.trim();
            if (!command.isEmpty() && !alreadyApplied(statement.getConnection(), command)) {
                statement.executeUpdate(command);
            }
        }
    }

    // These checks cover the ALTER statements in our checked-in SQL files.
    private static boolean alreadyApplied(Connection connection, String command) throws SQLException {
        String[] words = command.split("\\s+");
        if (words.length < 5 || !words[0].equalsIgnoreCase("ALTER") || !words[1].equalsIgnoreCase("TABLE")) {
            return false;
        }

        String table = words[2];
        String action = words[3];
        String objectType = words[4];
        if (action.equalsIgnoreCase("DROP") && objectType.equalsIgnoreCase("CHECK") && words.length >= 6) {
            return !constraintExists(connection, table, words[5]);
        }
        if (action.equalsIgnoreCase("ADD") && objectType.equalsIgnoreCase("CONSTRAINT") && words.length >= 6) {
            return constraintExists(connection, table, words[5]);
        }
        if (action.equalsIgnoreCase("DROP") && objectType.equalsIgnoreCase("COLUMN") && words.length >= 6) {
            try (ResultSet columns = connection.getMetaData().getColumns(connection.getCatalog(), null, table, words[5])) {
                return !columns.next();
            }
        }
        boolean addingColumn = action.equalsIgnoreCase("ADD") && objectType.equalsIgnoreCase("COLUMN");
        boolean generatingIds = action.equalsIgnoreCase("MODIFY")
                && objectType.equalsIgnoreCase("COLUMN")
                && words[words.length - 1].equalsIgnoreCase("AUTO_INCREMENT");
        if ((addingColumn || generatingIds) && words.length >= 6) {
            String column = words[5];
            try (ResultSet columns = connection.getMetaData().getColumns(connection.getCatalog(), null, table, column)) {
                if (columns.next()) {
                    return addingColumn || "YES".equals(columns.getString("IS_AUTOINCREMENT"));
                }
            }
        }
        return false;
    }

    private static boolean constraintExists(Connection connection, String table, String name) throws SQLException {
        String sql = """
                SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND CONSTRAINT_NAME = ?
                """;
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, table);
            query.setString(2, name);
            try (ResultSet rows = query.executeQuery()) { return rows.next(); }
        }
    }
}