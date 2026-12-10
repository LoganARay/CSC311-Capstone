package edu.farmingdale.csc311capstone.MoleMiner;

import edu.farmingdale.csc311capstone.MediaFiles;
import javafx.scene.media.AudioClip;
import javafx.scene.media.MediaPlayer;

/**
 * Mole Miner's sounds, all from SpikyAndrew's "Playful 8-bit Sounds & Music" pack (see CREDITS), files unchanged
 * and renamed:
 * <ul>
 *   <li>walk_music.wav (Playful_Stage - Loopable): the tune that plays only while the miner is moving</li>
 *   <li>game_over.wav (Playful_GameOver), round_clear.wav (Playful_LevelUp), bonus.wav (Playful_MajorPickup),
 *       miner_hit.wav (Playful_Hit)</li>
 * </ul>
 * pump.wav is one stroke cut from Garuda1982's "Air pump" on Freesound (CC0): 12.45 s to 13.05 s of the
 * recording, made 6.7 dB louder, with a short fade in and out. It plays on every pump.
 * pump_shot.mp3 is coltptrhun's "Webshooting Sound Effect" on Freesound, unchanged and renamed: the pump line
 * shooting out.
 * pop.wav is cut from Tean_Brits29's "Balloon Popping" on Freesound (CC BY-NC 4.0): 0.35 s to 0.85 s of the
 * recording, made 6.1 dB louder, with a short fade in and out. It plays when a critter pops.
 * rock_fall.wav and rock_land.wav are cut from Artninja's "rock_falls_big_impact_pt_2_08012026" on Freesound
 * (CC BY 4.0): rock_fall is 71.65 s to 72.25 s (a tumbling rumble, 5 dB louder) and plays when a rock starts
 * to drop; rock_land is 0.15 s to 0.90 s (one big impact, 3 dB quieter) and plays when it hits the ground.
 * squash.wav is zimbot's "Smush.wav" on Freesound (CC BY 4.0): the first 0.6 s, made 3 dB quieter, with a
 * short fade out. It plays when a rock flattens a critter.
 * If a sound can't be loaded (or the computer has no sound), the game just plays without it.
 */
public class MoleMinerAudio {

    private static final String FOLDER = "/edu/farmingdale/csc311capstone/MoleMinerSounds/";
    public static final double WALK_MUSIC_VOLUME = 0.35;
    public static final double JINGLE_VOLUME = 0.5;
    public static final double EFFECT_VOLUME = 0.6;
    /** The walking tune keeps going this many ticks after the miner stops, so tiny pauses don't make it stutter. */
    private static final int WALK_GRACE_TICKS = 6;

    private MediaPlayer walkMusic;
    private boolean walkPlaying;
    private int stillTicks;
    private final AudioClip gameOver = clip("game_over.wav");
    private final AudioClip roundClear = clip("round_clear.wav");
    private final AudioClip bonus = clip("bonus.wav");
    private final AudioClip minerHit = clip("miner_hit.wav");
    private final AudioClip pump = clip("pump.wav");
    private final AudioClip pumpShot = clip("pump_shot.mp3");
    private final AudioClip pop = clip("pop.wav");
    private final AudioClip rockFall = clip("rock_fall.wav");
    private final AudioClip rockLand = clip("rock_land.wav");
    private final AudioClip squash = clip("squash.wav");

    // What the game was doing last frame, to spot when something just happened
    private MoleMinerGame lastGame;
    private boolean wasDying, wasRoundClear, wasGameOver;
    private int lastBonuses;
    private int lastPumps;
    private int lastShots;
    private int lastPops;
    private int lastRockFalls;
    private int lastRocksLanded;
    private int lastSquashes;

    public MoleMinerAudio() {
        try {
            java.net.URL url = MoleMinerAudio.class.getResource(FOLDER + "walk_music.wav");
            if (url != null) {
                walkMusic = new MediaPlayer(MediaFiles.open(url));
                walkMusic.setCycleCount(MediaPlayer.INDEFINITE);
                walkMusic.setVolume(WALK_MUSIC_VOLUME);
            }
        } catch (Exception e) {
            walkMusic = null; // no sound on this computer
        }
    }

    private static AudioClip clip(String name) {
        try {
            java.net.URL url = MoleMinerAudio.class.getResource(FOLDER + name);
            return url == null ? null : new AudioClip(url.toExternalForm());
        } catch (Exception e) {
            return null;
        }
    }

    private static void play(AudioClip clip, double volume) {
        if (clip != null) {
            clip.play(volume);
        }
    }

    /** Called every tick while a game is on screen (game may be null on the title screen). */
    public void update(MoleMinerGame game) {
        if (game == null) {
            setWalking(false);
            return;
        }
        if (game != lastGame) {
            // A new game: start fresh
            lastGame = game;
            wasDying = wasRoundClear = wasGameOver = false;
            lastBonuses = game.bonusesTaken;
            lastPumps = game.pumpCount;
            lastShots = game.pumpShots;
            lastPops = game.popCount;
            lastRockFalls = game.rockFalls;
            lastRocksLanded = game.rocksLanded;
            lastSquashes = game.squashCount;
        }
        if (game.dying && !wasDying) {
            play(minerHit, EFFECT_VOLUME);
        }
        if (game.roundClear && !wasRoundClear) {
            play(roundClear, JINGLE_VOLUME);
        }
        if (game.gameOver && !wasGameOver) {
            play(gameOver, JINGLE_VOLUME);
        }
        if (game.bonusesTaken > lastBonuses) {
            play(bonus, EFFECT_VOLUME);
        }
        if (game.pumpShots > lastShots) {
            play(pumpShot, EFFECT_VOLUME);
        }
        if (game.rockFalls > lastRockFalls) {
            play(rockFall, EFFECT_VOLUME);
        }
        if (game.squashCount > lastSquashes) {
            play(squash, EFFECT_VOLUME);
        }
        if (game.rocksLanded > lastRocksLanded) {
            if (rockFall != null) {
                rockFall.stop(); // the rumble ends when it hits the ground
            }
            play(rockLand, EFFECT_VOLUME);
        }
        if (game.popCount > lastPops) {
            play(pop, EFFECT_VOLUME); // the last pump pops him, so the pop plays instead of the pump
        } else if (game.pumpCount > lastPumps) {
            play(pump, EFFECT_VOLUME);
        }
        wasDying = game.dying;
        wasRoundClear = game.roundClear;
        wasGameOver = game.gameOver;
        lastBonuses = game.bonusesTaken;
        lastPumps = game.pumpCount;
        lastShots = game.pumpShots;
        lastPops = game.popCount;
        lastRockFalls = game.rockFalls;
        lastRocksLanded = game.rocksLanded;
        lastSquashes = game.squashCount;

        // The walking tune: only while he moves
        boolean moving = game.minerMoving && !game.dying && !game.roundClear && !game.gameOver;
        stillTicks = moving ? 0 : stillTicks + 1;
        setWalking(stillTicks <= WALK_GRACE_TICKS && !game.dying && !game.roundClear && !game.gameOver);
    }

    private void setWalking(boolean on) {
        if (walkMusic == null || on == walkPlaying) {
            return;
        }
        walkPlaying = on;
        if (on) {
            walkMusic.play();
        } else {
            walkMusic.pause(); // picks up where it left off next time he moves
        }
    }

    /** Stops everything (leaving the game). */
    public void stopAll() {
        setWalking(false);
        if (walkMusic != null) {
            walkMusic.stop();
        }
        for (AudioClip c : new AudioClip[]{gameOver, roundClear, bonus, minerHit, pump, pumpShot, pop, rockFall, rockLand, squash}) {
            if (c != null) {
                c.stop();
            }
        }
    }

    /** Back to the start of the tune (a new game). */
    public void restartMusic() {
        if (walkMusic != null) {
            walkMusic.stop();
            walkPlaying = false;
        }
    }
}
