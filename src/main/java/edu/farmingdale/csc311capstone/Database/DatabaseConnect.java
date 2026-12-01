package edu.farmingdale.csc311capstone.Database;

import java.sql.*;

public class DatabaseConnect {

    private static final String URL =
            "jdbc:sqlserver://csc311.database.windows.net:1433;"
                    + "databaseName=CSC311-Arcade;"
                    + "encrypt=true;"
                    + "trustServerCertificate=false;"
                    + "loginTimeout=30;";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(
                URL,
                "CloudSA076db247",
                "Password0"
        );
    }

    public static boolean usernameExists(String username) throws SQLException {
        String sql = """
            SELECT username FROM dbo.player
            WHERE username = ?
            """;
        try (Connection conn = DatabaseConnect.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static boolean login(String username, String password) throws SQLException {
        String sql = """
            SELECT username FROM dbo.player, password FROM dbo.player
            WHERE username = ? ?
            """;
        try (Connection conn = DatabaseConnect.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, password);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}
