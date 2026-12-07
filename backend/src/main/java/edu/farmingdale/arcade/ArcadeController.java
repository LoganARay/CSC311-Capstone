package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class ArcadeController {
    private final AccountStore accounts;
    private final SessionStore sessions;
    private final AuthenticationLimit authenticationLimit;
    private final ArcadeStore arcade;

    ArcadeController(AccountStore accounts, SessionStore sessions, AuthenticationLimit authenticationLimit,
                     ArcadeStore arcade) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.authenticationLimit = authenticationLimit;
        this.arcade = arcade;
    }

    @PostMapping("/auth/login")
    Session login(@Valid @RequestBody Login login, HttpServletRequest request) {
        return authenticationLimit.run(request.getRemoteAddr(), login.username(),
                () -> sessions.open(accounts.authenticate(login)));
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Session register(@Valid @RequestBody Login login, HttpServletRequest request) {
        return authenticationLimit.run(request.getRemoteAddr(), login.username(),
                () -> sessions.open(accounts.register(login)));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader("Authorization") String authorization) {
        sessions.revoke(SessionStore.bearer(authorization));
    }

    @GetMapping({"/account", "/profile"})
    Account account(@AuthenticationPrincipal Account account) { return account; }

    @GetMapping("/developer")
    Map<String, Boolean> developer(@AuthenticationPrincipal Account account) {
        return Map.of("developer", account.developer());
    }

    @GetMapping("/home")
    Map<String, Object> home(@AuthenticationPrincipal Account account) {
        var statistics = statistics(account, true);
        return Map.of("account", account, "records", arcade.records(account.id()), "runs", statistics.runs(),
                "wins", statistics.wins(), "playtimeMs", statistics.playtimeMs(),
                "recent", statistics.history().stream().limit(20).toList());
    }

    @GetMapping("/statistics")
    Statistics statistics(@AuthenticationPrincipal Account account,
                          @RequestParam(defaultValue = "false") boolean expandedModes) {
        List<Run> history = arcade.history(account.id(), false);
        if (!expandedModes) history = history.stream().filter(run -> !run.mode().requiresVictory()).toList();
        return new Statistics(history.size(), history.stream().filter(run -> run.outcome() == Outcome.VICTORY).count(),
                history.stream().filter(run -> run.outcome() == Outcome.DEFEAT).count(),
                history.stream().mapToLong(Run::durationMs).sum(),
                history.stream().mapToInt(Run::highestLevel).max().orElse(0), history);
    }

    @GetMapping("/activity")
    List<Run> activity(@AuthenticationPrincipal Account account) { return arcade.history(account.id(), true); }

    @PostMapping("/results")
    Saved submit(@AuthenticationPrincipal Account account, @Valid @RequestBody Run run) {
        return new Saved(arcade.submit(account.id(), run));
    }

    @GetMapping("/high-scores")
    Map<ArcadeMode, Integer> scores(@AuthenticationPrincipal Account account,
                                  @RequestParam(defaultValue = "false") boolean expandedModes) {
        var records = arcade.records(account.id());
        if (expandedModes) return records;
        var compatible = new EnumMap<ArcadeMode, Integer>(ArcadeMode.class);
        records.forEach((mode, best) -> { if (!mode.requiresVictory()) compatible.put(mode, best); });
        return compatible;
    }

    @GetMapping("/high-scores/{mode}")
    Saved best(@AuthenticationPrincipal Account account, @PathVariable ArcadeMode mode) {
        return new Saved(arcade.best(account.id(), mode));
    }

    @GetMapping("/high-scores/{mode}/standing")
    Standing standing(@AuthenticationPrincipal Account account, @PathVariable ArcadeMode mode) {
        return arcade.standing(account.id(), mode);
    }

    @GetMapping("/leaderboards")
    Rankings leaderboard(@AuthenticationPrincipal Account account, @RequestParam ArcadeMode mode,
                         @RequestParam(required = false) Instant since) {
        if (since != null && since.isBefore(Instant.EPOCH)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return arcade.leaderboard(mode, account == null ? null : account.id(), since);
    }

    @GetMapping("/leaderboards/dated")
    ResponseEntity<Boolean> datedLeaderboards() {
        return ResponseEntity.ok(true);
    }
}
