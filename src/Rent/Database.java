package Rent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens the MySQL connection. Set DB_URL, DB_USER and DB_PASSWORD to match your own login. */
final class Database {

    private Database() {
    }

    static Connection connect() throws SQLException {
        return DriverManager.getConnection(
                setting("DB_URL", "jdbc:mysql://localhost:3306/rentcar"),
                setting("DB_USER", "root"),
                setting("DB_PASSWORD", ""));
    }

    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }
}
