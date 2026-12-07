package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.Account;
import edu.farmingdale.arcade.ArcadeData.Login;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class AccountStore {
    private final JdbcTemplate jdbc;
    private final int developerId;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);
    private final String dummyHash = bcrypt.encode("unused-login-placeholder");

    AccountStore(JdbcTemplate jdbc, @Value("${arcade.developer-player-id}") int developerId) {
        this.jdbc = jdbc;
        this.developerId = developerId;
    }

    Account register(Login request) {
        if (request.username().length() < 4 || request.password().length() < 8
                || request.password().length() > 20 || !request.username().strip().equals(request.username())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        checkPasswordLength(request.password());
        String hash = bcrypt.encode(request.password());
        try {
            List<Integer> created = jdbc.query("""
                    INSERT INTO dbo.player (username, passW, password_bcrypt)
                    OUTPUT inserted.id
                    SELECT ?, N'', ?
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dbo.player WITH (UPDLOCK, HOLDLOCK) WHERE username = ?
                    )
                    """, (row, i) -> row.getInt(1), request.username(), hash, request.username());
            if (created.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT);
            return account(created.getFirst(), request.username());
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    Account authenticate(Login request) {
        checkPasswordLength(request.password());
        List<Credential> rows = jdbc.query("""
                SELECT TOP (2) id, username, passW, password_bcrypt FROM dbo.player WHERE username = ?
                """, (row, i) -> new Credential(row.getInt(1), row.getString(2), row.getString(3),
                row.getString(4)), request.username());
        if (rows.size() != 1) {
            bcrypt.matches(request.password(), dummyHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Credential stored = rows.getFirst();
        if (stored.hash() != null) {
            if (!bcrypt.matches(request.password(), stored.hash())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
        } else {
            boolean matches = MessageDigest.isEqual(stored.legacy().getBytes(StandardCharsets.UTF_8),
                    request.password().getBytes(StandardCharsets.UTF_8));
            if (!matches) {
                bcrypt.matches(request.password(), dummyHash);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            String hash = bcrypt.encode(request.password());
            int upgraded = jdbc.update("""
                    UPDATE dbo.player SET password_bcrypt = ?, passW = N''
                    WHERE id = ? AND password_bcrypt IS NULL
                    """, hash, stored.id());
            if (upgraded == 0) {
                String concurrentHash = jdbc.queryForObject(
                        "SELECT password_bcrypt FROM dbo.player WHERE id = ?", String.class, stored.id());
                if (!bcrypt.matches(request.password(), concurrentHash)) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
                }
            }
        }
        return account(stored.id(), stored.username());
    }

    private static void checkPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private Account account(int id, String name) {
        return new Account(id, name, id == developerId && "JaskaranBhogal".equals(name));
    }

    private record Credential(int id, String username, String legacy, String hash) {
        @Override public String toString() { return "Credential[redacted]"; }
    }
}
