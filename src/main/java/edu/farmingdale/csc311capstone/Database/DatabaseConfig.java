package edu.farmingdale.csc311capstone.Database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {
    private static final String CONNECTION_URL =
            "jdbc:sqlserver://csc311.database.windows.net:1433;"
                    + "database=csc311-Arcade;"
                    + "encrypt=true;"
                    + "trustServerCertificate=false;"
                    + "hostNameInCertificate=*.database.windows.net;"
                    + "authentication=ActiveDirectoryInteractive;"
                    + "loginTimeout=30;";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(CONNECTION_URL);
    }
}