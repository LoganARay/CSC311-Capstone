package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.Account;
import edu.farmingdale.arcade.ArcadeData.Outcome;
import edu.farmingdale.arcade.ArcadeData.Run;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ArcadeStoreTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ArcadeStore store = new ArcadeStore(jdbc, JsonMapper.builder().build());

    @Test
    void anIneligibleRunCannotTouchTheDatabase() {
        var run = ArcadeHttpTest.run(ArcadeMode.PAC_CLASSIC, false);
        var failure = assertThrows(ResponseStatusException.class, () -> store.submit(11, run));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, failure.getStatusCode());
        verifyNoInteractions(jdbc);
    }

    @Test
    void duplicateRunCannotRaiseScoresOrClaimAnotherAccount() {
        Run run = ArcadeHttpTest.run(ArcadeMode.STORY, true);
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("COUNT(*)"), eq(Integer.class), eq(run.runId().toString()), eq(11),
                eq("bomberman"), eq("STORY"))).thenReturn(1);
        when(jdbc.queryForObject(contains("COUNT(*)"), eq(Integer.class), eq(run.runId().toString()), eq(12),
                eq("bomberman"), eq("STORY"))).thenReturn(0);
        when(jdbc.queryForObject(contains("COALESCE(bomb_hs"), eq(Integer.class), eq(11))).thenReturn(900);

        assertEquals(900, store.submit(11, run));
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> store.submit(12, run)).getStatusCode());
        verify(jdbc, never()).update(startsWith("UPDATE"), anyInt(), anyInt(), anyInt());
    }

    @Test
    void ranksBlitzByFastestWinningTimeAndUsesTheExistingColumn() {
        Run run = ArcadeHttpTest.run(ArcadeMode.TETRIS_BLITZ, true);
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("COALESCE(tetris_hl"), eq(Integer.class), eq(11))).thenReturn(54);
        assertEquals(54, store.submit(11, run));
        verify(jdbc).update(contains("tetris_hl > ?"), eq(60), eq(11), eq(60));
        var loss = new Run(run.runId(), run.mode(), 0, run.highestLevel(), run.completedLevels(),
                Outcome.DEFEAT, run.durationMs(), run.completedAt(), run.metrics(), true);
        assertEquals(54, store.submit(11, loss));
        verify(jdbc, times(1)).update(startsWith("UPDATE"), anyInt(), anyInt(), anyInt());
        var invalidTime = new Run(run.runId(), run.mode(), 1, run.highestLevel(), run.completedLevels(),
                run.outcome(), run.durationMs(), run.completedAt(), run.metrics(), true);
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY,
                assertThrows(ResponseStatusException.class, () -> store.submit(11, invalidTime)).getStatusCode());
    }

    @Test
    void sessionExpiresAndCanBeRevokedBeforeExpiry() {
        var now = new AtomicReference<>(Instant.EPOCH);
        var sessions = new SessionStore(new Clock() {
            @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        });
        Account account = new Account(4, "Test", false);
        var first = sessions.open(account);
        var second = sessions.open(account);
        assertNotEquals(first.token(), second.token());
        assertEquals(account, sessions.find(first.token()));
        sessions.revoke(first.token());
        assertNull(sessions.find(first.token()));
        assertEquals(account, sessions.find(second.token()));
        now.set(second.expiresAt());
        assertNull(sessions.find(second.token()));
    }
}
