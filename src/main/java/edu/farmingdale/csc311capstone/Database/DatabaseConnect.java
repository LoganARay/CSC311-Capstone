package edu.farmingdale.csc311capstone.Database;

import java.sql.*;
import java.util.ArrayList;

import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.HelloApplication;

public class DatabaseConnect {
    private record VerifiedLogin(String loginName, GameResult.Player player) {}
    private static volatile VerifiedLogin verifiedLogin;

    public static GameResult.Player playerFor(String username) {
        VerifiedLogin verified = verifiedLogin;
        return verified != null && verified.loginName().equals(username)
                ? verified.player() : GameResult.Player.unresolved(username);
    }
    public static void clearPlayer() { verifiedLogin = null; }

    private static GameResult.Player resolvePlayer(Connection connection, String username) {
        // Discover an actual single-column primary key; never guess a schema column or an ID.
        try {
            String primaryKey = null;
            try (ResultSet keys = connection.getMetaData().getPrimaryKeys(connection.getCatalog(), "dbo", "player")) {
                while (keys.next()) {
                    if (primaryKey != null) return GameResult.Player.unresolved(username);
                    primaryKey = keys.getString("COLUMN_NAME");
                }
            }
            if (primaryKey == null) return GameResult.Player.unresolved(username);
            try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM dbo.player WHERE username = ?")) {
                statement.setQueryTimeout(10); statement.setString(1, username);
                try (ResultSet row = statement.executeQuery()) {
                    if (!row.next()) return GameResult.Player.unresolved(username);
                    String id = row.getString(primaryKey), canonicalName = row.getString("username");
                    if (id == null || id.isBlank() || row.next()) return GameResult.Player.unresolved(username);
                    return new GameResult.Player(GameResult.Identity.VERIFIED, id, canonicalName);
                }
            }
        } catch (SQLException | RuntimeException unavailable) {
            return GameResult.Player.unresolved(username);
        }
    }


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
        clearPlayer();
        String sql = """
            SELECT passW FROM dbo.player
            WHERE username = ?
            """;
        boolean accepted = false;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(10);
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) if (password.equals(rs.getString(1))) { accepted = true; break; }
            }
        }
        if (accepted) verifiedLogin = new VerifiedLogin(username, resolvePlayer(conn, username));
        return accepted;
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
        boolean created;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(10);
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, username);
            created = stmt.executeUpdate() == 1;
        }
        if (created) verifiedLogin = new VerifiedLogin(username, resolvePlayer(conn, username));
        return created;
    }

    public static void updateTetrisHighScore(int score, String sql) throws SQLException {
        String username = HelloApplication.username;
        if (username == null) {
            return;
        }
        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, score);
            stmt.setString(2, username);
            stmt.setInt(3, score);
            stmt.executeUpdate();
        }
    }

    public static ArrayList<LeaderBoardEntry> retriveLeaderBoard(String sql) throws SQLException{
        ArrayList leaderboard= new ArrayList<>();
        if (sql == null) {
            return null;
        }
        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                String username = rs.getString(1);
                int score = rs.getInt(2);

                leaderboard.add(new LeaderBoardEntry(username, score));
            }
        }
        return leaderboard;
    }

}
