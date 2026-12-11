package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.Account;
import edu.farmingdale.arcade.ArcadeData.Outcome;
import edu.farmingdale.arcade.ArcadeData.Run;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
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
    void createsBlitzRecordAndOnlyReplacesItWithAFasterVictory() {
        String update = "UPDATE dbo.player SET tetris_hl = ? WHERE id = ? "
                + "AND (COALESCE(tetris_hl, 0) <= 0 OR tetris_hl > ?)";
        var storedBest = new AtomicInteger();
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(1);
        when(jdbc.update(eq(update), anyInt(), eq(11), anyInt())).thenAnswer(call -> {
            int score = call.getArgument(1);
            assertEquals(score, (int) call.getArgument(3));
            int previous = storedBest.get();
            if (previous != 0 && previous <= score) return 0;
            storedBest.set(score);
            return 1;
        });
        when(jdbc.queryForObject(contains("COALESCE(tetris_hl"), eq(Integer.class), eq(11)))
                .thenAnswer(call -> storedBest.get());

        assertEquals(97, store.submit(11, blitz(Outcome.VICTORY, 97, 97_299)));
        assertEquals(84, store.submit(11, blitz(Outcome.VICTORY, 84, 84_999)));
        assertEquals(84, store.submit(11, blitz(Outcome.VICTORY, 101, 101_000)));
        assertEquals(84, store.submit(11, blitz(Outcome.DEFEAT, 0, 12_500)));
        verify(jdbc, times(3)).update(startsWith("UPDATE"), anyInt(), anyInt(), anyInt());
        verify(jdbc, times(4)).update(any(PreparedStatementCreator.class));
    }

    @Test
    void writesBlitzSecondsAndMillisecondsToSeparateHistoryColumns() throws Exception {
        var run = blitz(Outcome.VICTORY, 97, 97_299);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(contains("INSERT INTO dbo.game_results"))).thenReturn(statement);
        when(jdbc.update(any(PreparedStatementCreator.class))).thenAnswer(call -> {
            PreparedStatementCreator insert = call.getArgument(0);
            assertSame(statement, insert.createPreparedStatement(connection));
            return 1;
        });
        when(jdbc.queryForObject(contains("COALESCE(tetris_hl"), eq(Integer.class), eq(11))).thenReturn(97);

        assertEquals(97, store.submit(11, run));
        verify(connection).prepareStatement(contains("WITH (UPDLOCK, HOLDLOCK) WHERE run_id = ?"));
        verify(statement).setString(1, run.runId().toString());
        verify(statement).setInt(2, 11);
        verify(statement).setString(3, "tetris");
        verify(statement).setString(4, "BLITZ");
        verify(statement).setLong(5, 97);
        verify(statement).setString(8, "VICTORY");
        verify(statement).setLong(9, 97_299);
        verify(statement).setString(12, run.runId().toString());
    }

    @Test
    void aRepeatedBlitzRunDoesNotChangeThePersonalBest() {
        Run run = blitz(Outcome.VICTORY, 97, 97_299);
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("COUNT(*)"), eq(Integer.class), eq(run.runId().toString()), eq(11),
                eq("tetris"), eq("BLITZ"))).thenReturn(1);
        when(jdbc.queryForObject(contains("COALESCE(tetris_hl"), eq(Integer.class), eq(11))).thenReturn(84);

        assertEquals(84, store.submit(11, run));
        verify(jdbc, never()).update(startsWith("UPDATE"), anyInt(), anyInt(), anyInt());
    }

    @Test
    void rejectsInconsistentBlitzResultsBeforeWritingHistory() {
        for (Run run : new Run[] {blitz(Outcome.VICTORY, 97_299, 97_299),
                blitz(Outcome.DEFEAT, 12, 12_500)}) {
            var failure = assertThrows(ResponseStatusException.class, () -> store.submit(11, run));
            assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, failure.getStatusCode());
        }
        verifyNoInteractions(jdbc);
    }

    @Test
    void standardDefeatAndMarathonVictoryStillStorePointsInTheirOwnColumns() {
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("COALESCE(tetris_h,"), eq(Integer.class), eq(11))).thenReturn(400);
        when(jdbc.queryForObject(contains("COALESCE(tetris_h6,"), eq(Integer.class), eq(11))).thenReturn(900);
        var standard = new Run(UUID.randomUUID(), ArcadeMode.TETRIS_STANDARD, 400, 2, 1, Outcome.DEFEAT,
                20_500, Instant.now(), Map.of(ArcadeData.Metric.TETRIS_LINES, 10L), true);
        var marathon = new Run(UUID.randomUUID(), ArcadeMode.TETRIS_MARATHON, 900, 21, 20, Outcome.VICTORY,
                300_500, Instant.now(), Map.of(ArcadeData.Metric.TETRIS_LINES, 200L), true);
        var marathonLoss = new Run(UUID.randomUUID(), ArcadeMode.TETRIS_MARATHON, 1000, 20, 19, Outcome.DEFEAT,
                300_500, Instant.now(), Map.of(ArcadeData.Metric.TETRIS_LINES, 195L), true);

        assertEquals(400, store.submit(11, standard));
        assertEquals(900, store.submit(11, marathon));
        assertEquals(900, store.submit(11, marathonLoss));
        verify(jdbc).update(contains("tetris_h < ?"), eq(400), eq(11), eq(400));
        verify(jdbc).update(contains("tetris_h6 < ?"), eq(900), eq(11), eq(900));
        verify(jdbc, times(2)).update(startsWith("UPDATE"), anyInt(), anyInt(), anyInt());
    }

    private static Run blitz(Outcome outcome, long score, long milliseconds) {
        return new Run(UUID.randomUUID(), ArcadeMode.TETRIS_BLITZ, score, 5, 4, outcome, milliseconds,
                Instant.now(), Map.of(ArcadeData.Metric.TETRIS_LINES, outcome == Outcome.VICTORY ? 40L : 39L), true);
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
