package sjsuclassrooms.config;

import java.io.Console;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import sjsuclassrooms.service.Passwords;

/** One-time local setup for the administrator account. The password is entered interactively. */
public final class CreateAdmin {
    public static void main(String[] args) throws Exception {
        String email = args.length > 0 ? args[0] : "admin@sjsu.edu";
        String first = args.length > 1 ? args[1] : "Admin_first";
        String last = args.length > 2 ? args[2] : "Admin_last";
        String studentId = args.length > 3 ? args[3] : "000000001";
        Console console = System.console();
        if (console == null) throw new IllegalStateException("Run this command from an interactive Terminal.");
        char[] secret = console.readPassword("Admin password: ");
        if (secret == null || secret.length < 8) throw new IllegalArgumentException("Password must be at least 8 characters.");
        Database database = Database.load(Path.of(""));
        String sql = "INSERT INTO Users(UserId,First_Name,Last_Name,Sjsu_Email,Password,Is_Admin,Is_Suspended) "
                + "VALUES(?,?,?,?,?,TRUE,FALSE) ON DUPLICATE KEY UPDATE First_Name=VALUES(First_Name),Last_Name=VALUES(Last_Name),"
                + "Sjsu_Email=VALUES(Sjsu_Email),Password=VALUES(Password),Is_Admin=TRUE,Is_Suspended=FALSE";
        try (Connection c=database.connect(); PreparedStatement s=c.prepareStatement(sql)) {
            s.setString(1,studentId); s.setString(2,first); s.setString(3,last); s.setString(4,email.toLowerCase());
            s.setString(5,Passwords.hash(new String(secret))); s.executeUpdate();
        } finally { java.util.Arrays.fill(secret, '\0'); }
        System.out.println("Administrator account is ready: " + email);
    }
}
