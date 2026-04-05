package canteen;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection:
 * one place to manage our database connection
 * other classes call getConnection()
 */
public class DBConn {
    private static final String URL = "jdbc:mariadb://localhost:3306/canteen_db"; // URL
    private static final String USER = "tyrell"; // username
    private static final String PASS = "1234"; // password

    // returns a live connection to canteen_db
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
