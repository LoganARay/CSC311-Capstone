package edu.farmingdale.csc311capstone.Database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

public final class DatabaseConfig {
    private static final String LOCAL_FILENAME = "database.local.properties";
    private static final String DEFAULT_URL = "jdbc:sqlserver://csc311.database.windows.net:1433;"
            + "databaseName=CSC311-Arcade;encrypt=true;trustServerCertificate=false;"
            + "loginTimeout=8;socketTimeout=15000;";

    private DatabaseConfig() {}

    public static Connection getConnection() throws SQLException {
        Path userConfig = Path.of(System.getProperty("user.home"), ".csc311-arcade", LOCAL_FILENAME);
        return getConnection(userConfig, Path.of(LOCAL_FILENAME), System.getenv());
    }

    static Connection getConnection(Path userConfig, Path projectConfig, Map<String, String> environment)
            throws SQLException {
        Properties config = new Properties();
        load(config, userConfig);
        load(config, projectConfig);
        String user = environment.getOrDefault("CSC311_DB_USER", config.getProperty("CSC311_DB_USER"));
        String password = environment.getOrDefault("CSC311_DB_PASSWORD", config.getProperty("CSC311_DB_PASSWORD"));
        if (user == null || user.isBlank() || password == null || password.isEmpty()) {
            throw new SQLException("Set CSC311_DB_USER and CSC311_DB_PASSWORD in the environment or "
                    + LOCAL_FILENAME, "08001");
        }
        String url = environment.getOrDefault("CSC311_DB_URL", config.getProperty("CSC311_DB_URL"));
        return DriverManager.getConnection(url == null || url.isBlank() ? DEFAULT_URL : url.strip(),
                user.strip(), password);
    }

    private static void load(Properties config, Path file) throws SQLException {
        try (var input = Files.newBufferedReader(file)) {
            config.load(input);
        } catch (NoSuchFileException absent) {
            // Both local configuration locations are optional.
        } catch (IOException | IllegalArgumentException failure) {
            throw new SQLException("Could not read the local arcade database configuration", "08001", failure);
        }
    }
}
