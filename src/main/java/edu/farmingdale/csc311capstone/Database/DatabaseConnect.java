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
        try (Connection conn = connect()) {
            return login(conn, username, password);
        }
    }

    static boolean login(Connection conn, String username, String password) throws SQLException {
        String sql = """
            SELECT passW FROM dbo.player
            WHERE username = ?
            """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(10);
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    if (password.equals(rs.getString(1))) return true;
                }
                return false;
            }
        }
    }

    public static boolean register(String username, String password) throws SQLException {
        try (Connection conn = connect()) {
            return register(conn, username, password);
        }
    }

    static boolean register(Connection conn, String username, String password) throws SQLException {
        // The existing schema has no unique constraint on usernames. Serialize the check and insert.
        String sql = """
            INSERT INTO dbo.player (username, passW)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM dbo.player WITH (UPDLOCK, HOLDLOCK) WHERE username = ?
            )
            """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(10);
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, username);
            return stmt.executeUpdate() == 1;
        }
    }
}
