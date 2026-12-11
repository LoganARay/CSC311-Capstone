package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ArcadeHttpTest {
    @LocalServerPort int port;
    @Autowired JsonMapper json;
    @MockitoBean AccountStore accounts;
    @MockitoBean ArcadeStore arcade;
    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void sessionsControlPrivateResourcesAndAllNineGamesUseTheirPublishedModes() throws Exception {
        var alice = new Account(11, "AliceDemo", true);
        var bob = new Account(12, "OtherDemo", false);
        when(accounts.register(new Login(alice.username(), "test-password"))).thenReturn(alice)
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT));
        when(accounts.authenticate(new Login(bob.username(), "test-password"))).thenReturn(bob);
        when(accounts.authenticate(new Login(bob.username(), "wrong-password")))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        when(arcade.submit(eq(alice.id()), any(Run.class))).thenReturn(400);
        var blitz = run(ArcadeMode.TETRIS_BLITZ, true);
        when(arcade.history(alice.id(), false)).thenReturn(List.of(blitz));
        when(arcade.history(alice.id(), true)).thenReturn(List.of(blitz));
        when(arcade.records(alice.id())).thenReturn(Map.of(ArcadeMode.STORY, 400, ArcadeMode.TETRIS_BLITZ, 60));
        when(arcade.records(bob.id())).thenReturn(Map.of());

        assertEquals(200, get("/actuator/health", null).statusCode());
        assertEquals(401, get("/api/statistics", null).statusCode());
        assertEquals(401, post("/api/auth/login", null, new Login(bob.username(), "wrong-password")).statusCode());
        var registration = post("/api/auth/register", null, new Login(alice.username(), "test-password"));
        assertEquals(201, registration.statusCode());
        assertEquals(409, post("/api/auth/register", null, new Login(alice.username(), "test-password")).statusCode());
        var aliceSession = json.readValue(registration.body(), Session.class);
        assertTrue(aliceSession.expiresAt().isAfter(Instant.now()));
        var bobToken = json.readValue(post("/api/auth/login", null, new Login(bob.username(), "test-password")).body(),
                Session.class).token();
        String token = aliceSession.token();
        assertEquals(alice, json.readValue(get("/api/account", token).body(), Account.class));
        assertEquals(bob, json.readValue(get("/api/profile", bobToken).body(), Account.class));
        assertTrue(json.readTree(get("/api/developer", token).body()).get("developer").asBoolean());

        var modes = List.of(ArcadeMode.PAC_CLASSIC, ArcadeMode.PONG_EASY, ArcadeMode.TETRIS_STANDARD,
                ArcadeMode.TETRIS_MARATHON, ArcadeMode.TETRIS_BLITZ,
                ArcadeMode.SNAKE_CLASSIC, ArcadeMode.BLACKJACK_CLASSIC, ArcadeMode.INVADERS_DEFENSE,
                ArcadeMode.MOLE_MINER, ArcadeMode.STORY, ArcadeMode.NORMAL);
        for (var mode : modes) {
            Run result = run(mode, true);
            var saved = post("/api/results", token, result);
            assertEquals(200, saved.statusCode(), mode.name());
            assertEquals(400, json.readTree(saved.body()).get("best").asInt());
            verify(arcade).submit(alice.id(), result);
        }
        var forgedIdentity = json.valueToTree(run(ArcadeMode.STORY, true));
        ((tools.jackson.databind.node.ObjectNode) forgedIdentity).put("playerId", bob.id());
        assertEquals(400, post("/api/results", token, forgedIdentity).statusCode());
        verify(arcade, never()).submit(eq(bob.id()), any());
        assertEquals(400, json.readTree(get("/api/high-scores", token).body()).get("STORY").asInt());
        assertFalse(json.readTree(get("/api/high-scores", token).body()).has("TETRIS_BLITZ"));
        assertEquals(60, json.readTree(get("/api/high-scores?expandedModes=true", token).body()).get("TETRIS_BLITZ").asInt());
        assertFalse(json.readTree(get("/api/high-scores", bobToken).body()).has("STORY"));

        assertEquals(200, get("/api/home", token).statusCode());
        assertEquals(200, get("/api/statistics", token).statusCode());
        assertEquals(0, json.readTree(get("/api/statistics", token).body()).get("history").size());
        assertEquals(1, json.readTree(get("/api/statistics?expandedModes=true", token).body()).get("history").size());
        assertEquals(200, get("/api/activity", token).statusCode());
        verify(arcade, atLeastOnce()).history(alice.id(), true);
        verify(arcade, never()).history(eq(bob.id()), anyBoolean());

        var date = LocalDate.of(2026, 12, 7);
        when(arcade.leaderboard(eq(ArcadeMode.STORY), isNull(), any())).thenReturn(new Rankings(
                List.of(new Ranking(1, "AliceDemo", "bomberman", "Story", 400, date, "11")),
                new Standing(0, 0)));
        var ranks = get("/api/leaderboards?mode=STORY&since=2026-12-01T00:00:00Z", null);
        assertEquals(200, ranks.statusCode());
        assertEquals(date.toString(), json.readTree(ranks.body()).get("leaders").get(0).get("achievedOn").asString());

        assertEquals(204, post("/api/auth/logout", token, Map.of()).statusCode());
        assertEquals(401, get("/api/account", token).statusCode());
        assertEquals(200, get("/api/account", bobToken).statusCode());
    }

    @Test
    void resultsEndpointAcceptsTheDesktopBlitzPayloadAndRejectsMismatchedUnits() throws Exception {
        var account = new Account(21, "BlitzDemo", false);
        var login = new Login(account.username(), "test-password");
        when(accounts.authenticate(login)).thenReturn(account);
        String token = json.readValue(post("/api/auth/login", null, login).body(), Session.class).token();
        var jdbc = mock(JdbcTemplate.class);
        var store = new ArcadeStore(jdbc, json);
        when(arcade.submit(eq(account.id()), any(Run.class)))
                .thenAnswer(call -> store.submit(account.id(), call.getArgument(1)));
        when(jdbc.update(any(PreparedStatementCreator.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("COALESCE(tetris_hl"), eq(Integer.class), eq(account.id()))).thenReturn(97);
        String payload = """
                {"runId":"%s","mode":"TETRIS_BLITZ","finalScore":%d,"highestLevel":5,"completedLevels":4,
                 "outcome":"VICTORY","durationMs":97299,"completedAt":"%s","metrics":{"TETRIS_LINES":40},"eligible":true}
                """;

        var saved = post("/api/results", token, json.readTree(payload.formatted(UUID.randomUUID(), 97, Instant.now())));
        assertEquals(200, saved.statusCode());
        assertEquals(97, json.readTree(saved.body()).get("best").asInt());
        var invalid = post("/api/results", token, json.readTree(payload.formatted(UUID.randomUUID(), 97299, Instant.now())));
        assertEquals(422, invalid.statusCode());
        verify(jdbc, times(1)).update(any(PreparedStatementCreator.class));
    }

    @Test
    void limitsRepeatedAuthenticationAttempts() throws Exception {
        var request = new Login("RateLimitDemo", "wrong-password");
        when(accounts.authenticate(request)).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        for (int i = 0; i < 8; i++) assertEquals(401, post("/api/auth/login", null, request).statusCode());
        var blocked = post("/api/auth/login", null, request);
        assertEquals(429, blocked.statusCode());
        assertEquals("60", blocked.headers().firstValue("Retry-After").orElseThrow());
    }

    static Run run(ArcadeMode mode, boolean eligible) {
        return new Run(UUID.randomUUID(), mode, mode.lowerIsBetter() ? 60 : 400, 3, 2, Outcome.VICTORY, 60000,
                Instant.parse("2026-12-07T12:00:00Z"), Map.of(), eligible);
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        return http.send(request(path, token).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String token, Object body) throws Exception {
        return http.send(request(path, token).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path, String token) {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        return builder;
    }
}
