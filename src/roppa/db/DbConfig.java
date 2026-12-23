package roppa.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DbConfig {
    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/roppa_db?useSSL=false&serverTimezone=Asia/Jakarta&characterEncoding=utf8";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "";

    private DbConfig() {}

    public static Connection getConnection() throws SQLException {
        String url = envOrDefault("ROPPA_DB_URL", DEFAULT_URL);
        String user = envOrDefault("ROPPA_DB_USER", DEFAULT_USER);
        String pass = envOrDefault("ROPPA_DB_PASS", DEFAULT_PASS);
        return DriverManager.getConnection(url, user, pass);
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val == null || val.isBlank()) ? fallback : val;
    }
}