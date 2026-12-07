package edu.farmingdale.csc311capstone.Database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseConfigTest {
    private static final String FILE_URL = "jdbc:csc311-config-test:file";
    private static final String OVERRIDE_URL = "jdbc:csc311-config-test:override";
    @TempDir Path directory;

    @Test
    void normalLaunchReadsLocalSettingsAndEnvironmentOverridesIndividualKeys() throws Exception {
        var userFile = directory.resolve("user.properties");
        var projectFile = directory.resolve("database.local.properties");
        Files.writeString(userFile, """
                CSC311_DB_USER=home-user
                CSC311_DB_PASSWORD=fixture-home-only
                CSC311_DB_URL=jdbc:csc311-config-test:file
                """);
        Files.writeString(projectFile, """
                CSC311_DB_USER=checkout-user
                CSC311_DB_PASSWORD=fixture=local;value
                """);

        assertJdbcSettings(userFile, projectFile, Map.of(), FILE_URL, "checkout-user", "fixture=local;value");
        assertJdbcSettings(userFile, projectFile, Map.of("CSC311_DB_PASSWORD", "fixture override"),
                FILE_URL, "checkout-user", "fixture override");
        assertJdbcSettings(userFile, projectFile, Map.of("CSC311_DB_USER", "automation-user", "CSC311_DB_URL", OVERRIDE_URL),
                OVERRIDE_URL, "automation-user", "fixture=local;value");
    }

    @Test
    void homeSettingsAndEnvironmentOnlyLaunchesRemainSupported() throws Exception {
        var userFile = directory.resolve("user.properties");
        var projectFile = directory.resolve("database.local.properties");
        Files.writeString(userFile, """
                CSC311_DB_USER=home-user
                CSC311_DB_PASSWORD=fixture-home-only
                CSC311_DB_URL=jdbc:csc311-config-test:file
                """);
        assertJdbcSettings(userFile, projectFile, Map.of(), FILE_URL, "home-user", "fixture-home-only");

        Files.delete(userFile);
        assertJdbcSettings(userFile, projectFile, Map.of("CSC311_DB_USER", "automation-user",
                        "CSC311_DB_PASSWORD", "fixture-env-only", "CSC311_DB_URL", OVERRIDE_URL),
                OVERRIDE_URL, "automation-user", "fixture-env-only");
    }

    @Test
    void missingCredentialsFailBeforeJdbcAndMentionTheLocalFile() {
        var error = assertThrows(SQLException.class, () -> DatabaseConfig.getConnection(
                directory.resolve("user.properties"), directory.resolve("database.local.properties"), Map.of()));
        assertEquals("08001", error.getSQLState());
        assertTrue(error.getMessage().contains("database.local.properties"));
    }

    private static void assertJdbcSettings(Path userFile, Path projectFile, Map<String, String> environment,
                                           String expectedUrl, String expectedUser, String expectedPassword)
            throws SQLException {
        Driver driver = new Driver() {
            @Override public Connection connect(String url, Properties properties) throws SQLException {
                if (!acceptsURL(url)) return null;
                assertEquals(expectedUrl, url);
                assertEquals(expectedUser, properties.getProperty("user"));
                assertEquals(expectedPassword, properties.getProperty("password"));
                throw new SQLException("Fixture received the expected configuration");
            }

            @Override public boolean acceptsURL(String url) {
                return url.startsWith("jdbc:csc311-config-test:");
            }

            @Override public java.sql.DriverPropertyInfo[] getPropertyInfo(String url, Properties properties) {
                return new java.sql.DriverPropertyInfo[0];
            }

            @Override public int getMajorVersion() { return 1; }
            @Override public int getMinorVersion() { return 0; }
            @Override public boolean jdbcCompliant() { return false; }
            @Override public Logger getParentLogger() { return Logger.getAnonymousLogger(); }
        };
        DriverManager.registerDriver(driver);
        try {
            var result = assertThrows(SQLException.class,
                    () -> DatabaseConfig.getConnection(userFile, projectFile, environment));
            assertEquals("Fixture received the expected configuration", result.getMessage());
        } finally {
            DriverManager.deregisterDriver(driver);
        }
    }
}
