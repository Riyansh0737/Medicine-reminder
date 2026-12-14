import java.sql.*;

public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/medicine_db";
    private static final String USER = "meduser";
    private static final String PASS = requireEnvironmentVariable("MEDICINE_DB_PASS");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    private static String requireEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Missing environment variable: " + name);
        }
        return value;
    }
}
