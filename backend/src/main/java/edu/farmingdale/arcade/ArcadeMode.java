package edu.farmingdale.arcade;

import java.util.Arrays;
import java.util.List;

public enum ArcadeMode {
    PONG_EASY("pong", "EASY", "AI · Easy", "pong_he"),
    PONG_MEDIUM("pong", "MEDIUM", "AI · Medium", "pong_hm"),
    PONG_HARD("pong", "HARD", "AI · Hard", "pong_hh"),
    PONG_LOCAL("pong", "LOCAL_MULTIPLAYER", "Local Multiplayer", "pong_hlm"),
    PONG_BLITZ("pong", "BLITZ", "Blitz · Human", "pong_hb"),
    PONG_BLITZ_EASY("pong", "BLITZ_EASY", "Blitz · AI Easy", "pong_hbe"),
    PONG_BLITZ_MEDIUM("pong", "BLITZ_MEDIUM", "Blitz · AI Medium", "pong_hbm"),
    PONG_BLITZ_HARD("pong", "BLITZ_HARD", "Blitz · AI Hard", "pong_hbh"),
    PAC_CLASSIC("pacman", "CLASSIC", "Classic", "pac_hc"),
    PAC_TIME_ATTACK("pacman", "TIME_ATTACK", "Time Attack", "pac_hta"),
    PAC_SPEED_UP("pacman", "SPEED_UP", "Speed-Up", "pac_hsu"),
    PAC_HARD("pacman", "HARD", "Hard Mode", "pac_hh"),
    PAC_GHOST_CHALLENGE("pacman", "GHOST_CHALLENGE", "Ghost Challenge", "pac_hgc"),
    TETRIS_STANDARD("tetris", "STANDARD", "Base Tetris", "tetris_h"),
    TETRIS_MARATHON("tetris", "MARATHON", "Marathon", "tetris_h6"),
    TETRIS_BLITZ("tetris", "BLITZ", "Blitz", "tetris_hl"),
    SNAKE_CLASSIC("snake", "CLASSIC", "Classic", "snake_hc"),
    SNAKE_WRAP("snake", "WRAP_AROUND", "Wrap Around", "snake_hwa"),
    SNAKE_RUSH("snake", "SPEED_RUSH", "Speed Rush", "snake_hsr"),
    SNAKE_OBSTACLES("snake", "OBSTACLES", "Obstacles", "snake_ho"),
    SNAKE_TIME_ATTACK("snake", "TIME_ATTACK", "Time Attack", "snake_hta"),
    BLACKJACK_CLASSIC("blackjack", "CLASSIC", "Classic", "bj_hc"),
    BLACKJACK_SPEED("blackjack", "SPEED", "Speed", "bj_hsp"),
    BLACKJACK_DOUBLE("blackjack", "DOUBLE_EXPOSURE", "Double Exposure", "bj_hde"),
    BLACKJACK_SURVIVAL("blackjack", "SURVIVAL", "Survival", "bj_hsv"),
    INVADERS_DEFENSE("invaders", "Planet Defense", "Planet Defense", "space_hpd"),
    INVADERS_EXTERMINATION("invaders", "Extermination", "Extermination", "space_he"),
    MOLE_MINER("moleminer", "Classic", "Classic", "dig_h"),
    STORY("bomberman", "STORY", "Story", "bomb_hs"),
    BOMBERMAN_TIME_ATTACK("bomberman", "TIME_ATTACK", "Time Attack", "bomb_hts"),
    BOSS_RUSH("bomberman", "BOSS_RUSH", "Boss Rush", "bomb_hbr"),
    NORMAL("breakout", "NORMAL", "Normal", "break_h"),
    MULTI_BALL("breakout", "MULTI_BALL", "Multi-Ball", "break_hmb"),
    BREAKOUT_TIME_ATTACK("breakout", "TIME_ATTACK", "Time Attack", "break_hta"),
    POWER_UP("breakout", "POWER_UP", "Power-Up", "break_hp");

    private final String gameId, mode, label, column;

    ArcadeMode(String gameId, String mode, String label, String column) {
        this.gameId = gameId;
        this.mode = mode;
        this.label = label;
        this.column = column;
    }

    public boolean lowerIsBetter() { return this == TETRIS_BLITZ; }
    public boolean requiresVictory() { return this == TETRIS_BLITZ || this == TETRIS_MARATHON; }

    public String gameId() { return gameId; }
    public String mode() { return mode; }
    public String label() { return label; }
    public String column() { return column; }

    @Override public String toString() { return label; }

    public static List<ArcadeMode> forGame(String gameId) {
        return Arrays.stream(values()).filter(mode -> mode.gameId.equals(gameId)).toList();
    }

    public static ArcadeMode forRun(String gameId, String mode) {
        return forGame(gameId).stream().filter(candidate -> candidate.mode.equals(mode))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown arcade mode"));
    }
}
