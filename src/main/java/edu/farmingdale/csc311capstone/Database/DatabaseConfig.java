package edu.farmingdale.csc311capstone.Database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConfig {
    private static final String DEFAULT_URL = "jdbc:sqlserver://csc311.database.windows.net:1433;"
            + "databaseName=CSC311-Arcade;encrypt=true;trustServerCertificate=false;"
            + "loginTimeout=8;socketTimeout=15000;";

    private DatabaseConfig() {}

    public static Connection getConnection() throws SQLException {
        String user = System.getenv("CSC311_DB_USER");
        String password = System.getenv("CSC311_DB_PASSWORD");
        if (user == null || user.isBlank() || password == null || password.isEmpty()) {
            throw new SQLException("Configure the arcade database credentials in the environment");
        }
        String url = System.getenv("CSC311_DB_URL");
        return DriverManager.getConnection(url == null || url.isBlank() ? DEFAULT_URL : url, user, password);
    }
}
