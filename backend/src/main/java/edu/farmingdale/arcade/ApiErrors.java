package edu.farmingdale.arcade;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Map<String, String>> invalidRequest() {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> rejected(ResponseStatusException failure) {
        var builder = ResponseEntity.status(failure.getStatusCode());
        if (failure.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) builder.header("Retry-After", "60");
        return builder.body(Map.of("error", HttpStatus.valueOf(failure.getStatusCode().value()).getReasonPhrase()));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseUnavailable(HttpServletRequest request, DataAccessException error) {
        Throwable cause = error.getMostSpecificCause();
        String state = cause instanceof java.sql.SQLException sql ? sql.getSQLState() : "unknown";
        int code = cause instanceof java.sql.SQLException sql ? sql.getErrorCode() : 0;
        LoggerFactory.getLogger(ApiErrors.class).warn("Database request failed (method={}, SQL state={}, code={})",
                request.getMethod(), state, code);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "Database unavailable"));
    }
}
