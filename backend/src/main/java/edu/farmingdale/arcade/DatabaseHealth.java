package edu.farmingdale.arcade;

import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

@Component
class DatabaseHealth implements HealthIndicator {
    private final ArcadeStore arcade;
    private String lastFailure;

    DatabaseHealth(ArcadeStore arcade) { this.arcade = arcade; }

    @Override
    public Health health() {
        try {
            arcade.verifySchema();
            report(null);
            return Health.up().build();
        } catch (DataAccessException error) {
            Throwable root = error.getMostSpecificCause();
            String reason = root instanceof java.sql.SQLException sql
                    ? "SQL state=" + sql.getSQLState() + ", code=" + sql.getErrorCode()
                    : error.getClass().getSimpleName();
            report(reason);
            return Health.down().build();
        }
    }

    private synchronized void report(String reason) {
        if (java.util.Objects.equals(reason, lastFailure)) return;
        var log = LoggerFactory.getLogger(DatabaseHealth.class);
        if (reason == null) log.info("Azure SQL schema is reachable");
        else log.warn("Azure SQL health check failed ({})", reason);
        lastFailure = reason;
    }
}
