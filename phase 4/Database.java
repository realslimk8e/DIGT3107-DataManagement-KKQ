import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Central place for JDBC connection settings. Reads db.properties if present. */
public final class Database {
    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties p = new Properties();
        try (FileInputStream f = new FileInputStream("db.properties")) {
            p.load(f);
        } catch (IOException ignored) {
            // fall back to defaults below
        }
        URL = env("DB_URL", p.getProperty("db.url",
                "jdbc:mysql://localhost:3308/ElmwoodGuestHouse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"));
        USER = env("DB_USER", p.getProperty("db.user", "elmwood_user"));
        PASSWORD = env("DB_PASSWORD", p.getProperty("db.password", "Elmwood#2026"));
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return (v == null || v.isEmpty()) ? fallback : v;
    }

    public static String describe() {
        return "URL=" + URL + "  user=" + USER
                + "  working dir=" + new File(".").getAbsoluteFile().getParent()
                + "  db.properties found=" + new File("db.properties").exists();
    }

    private Database() { }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}