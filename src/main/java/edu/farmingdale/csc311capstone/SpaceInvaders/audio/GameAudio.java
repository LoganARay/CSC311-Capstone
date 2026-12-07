package edu.farmingdale.csc311capstone.SpaceInvaders.audio;

import edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination;

import java.util.Map;

/**
 * The game's music and sound effects. Music (SKYETUNES by Skye Ash). The level song ("2-27-2016") plays on a loop while a stage is on, from
 * the start of each stage; it pauses with the game and stops on the map, the name entry and when the
 * run is left. The title song ("11-8-2012") plays on a loop on the main menu, the mode select and the
 * scoreboard, and fades out with the fizzle when Extermination is picked.
 */
public final class GameAudio {
    public static final String TITLE_MUSIC = "title_music.mp3";
    private static final double TITLE_MUSIC_VOLUME = 0.5;   // 0 to 1
    public static final String LEVEL_MUSIC = "level_music.mp3";
    private static final double LEVEL_MUSIC_VOLUME = 0.5;   // 0 to 1
    /**
     * The whole song plays, intro first; from then on it loops from the beat drop to the end: on reaching
     * LOOP_END it jumps back to LOOP_START. They're 48 bars apart, and the song's last 2 bars blend into
     * the build-up that leads into the drop, so the jump sounds like the song carries on.
     */
    private static final double LEVEL_MUSIC_LOOP_START = 32.579;  // s, the beat drop
    private static final double LEVEL_MUSIC_LOOP_END = 130.208;   // s, the end of the song
    /**
     * The boss song (SKYETUNES "4-1-2016 - 1"), for the boss part of a stage with an asteroid: it starts as the
     * asteroid crosses the middle of the screen, fading in as the asteroid moves off, while the level song has
     * faded away under the rumble. Its 27 s build-up plays once, then it loops from the drop to the end
     * (65 bars at about 139 BPM); the last 2 bars blend into the build-up's last 2 bars, so the jump sounds like
     * the song carries on.
     */
    public static final String BOSS_MUSIC = "boss_music.mp3";
    private static final double BOSS_MUSIC_VOLUME = 0.5;     // 0 to 1
    private static final double BOSS_MUSIC_LOOP_START = 27.696;  // s, the drop
    private static final double BOSS_MUSIC_LOOP_END = 140.001;   // s, the end of the song
    /**
     * Planet Defense's song (SKYETUNES "6-10-2015 - 1" by Skye Ash, CC0). It plays from the intro on and never
     * restarts between waves. After the whole song it loops from LOOP_START to LOOP_END: the 0.5 s before
     * LOOP_END is crossfaded into the 0.5 s before LOOP_START (the same music, 60.6 s apart), and 1 s of the music
     * after LOOP_START is added at the end, so the jump back sounds like the song carries on.
     */
    public static final String DEFENSE_MUSIC = "defense_music.mp3";
    /**
     * 0 to 1. Set so the song is about as loud as the cannon's shot in the game, below the march and the
     * explosions, so it never drowns out the sound effects.
     */
    private static final double DEFENSE_MUSIC_VOLUME = 0.1;
    private static final double DEFENSE_MUSIC_LOOP_START = 26.643;  // s
    private static final double DEFENSE_MUSIC_LOOP_END = 87.300;    // s
    private javafx.scene.media.MediaPlayer musicPlayer;
    /**
     * The asteroid's rumble ("Earthquake" by NoahBangs, freesound.org, CC BY 4.0, credit required): a 22 s
     * stretch of it that loops, played while the asteroid passes, loud enough to mostly drown out the level song.
     */
    private static final String RUMBLE_SOUND = "asteroid_rumble.mp3";
    private static final double RUMBLE_VOLUME = 0.9;   // 0 to 1, at its loudest
    private javafx.scene.media.MediaPlayer rumblePlayer;
    private String musicPlaying;   // which song musicPlayer has, TITLE_MUSIC or LEVEL_MUSIC
    private final java.util.Set<String> musicFailed = new java.util.HashSet<>(); // songs that couldn't be loaded

    /**
     * Sound effects (Juhani Junkala's "512 Sound Effects (8-bit style)", OpenGameArt, CC0), played as things
     * happen in a run or while trying a level in the sandbox. Each one is loaded the first time it's needed.
     * The full-power rocket sound is PedroGuyman's "Futuristic Grenade Launcher" (Freesound, CC0).
     */
    private static final String PLAYER_SHOT_SOUND = "player_shot.wav";
    private static final double PLAYER_SHOT_VOLUME = 0.22;  // 0 to 1; quiet, since it plays with every shot
    private static final String PLAYER_ROCKET_SOUND = "player_rocket.wav";
    private static final double PLAYER_ROCKET_VOLUME = 0.22; // all bullet sounds use the same volume
    /** Rockets fire about 7 times a second; the sound plays at most once per this many seconds, like an autocannon's beat. */
    private static final double PLAYER_ROCKET_SOUND_GAP = 0.27;
    private static final String ENEMY_SHOT_SOUND = "enemy_shot.wav";
    private static final double ENEMY_SHOT_VOLUME = 0.60;
    /** Enemies can fire dozens of bullets at once; the sound plays at most once per this many seconds. */
    private static final double ENEMY_SHOT_SOUND_GAP = 0.10;
    /**
     * The bombs' sounds, each cut to exactly as long as its animation, fading in and out with it. The laser is
     * frosty ham's "Laser Beam" (OpenGameArt, CC0): 3 s like the beam, fading in over 0.15 s and out over the
     * last 0.4 s like the picture. The barrier is Breviceps' "Ethereal Teleport" (Freesound, CC0): a 2.6 s
     * stretch of its swell, like the barrier's 2 s hold and 0.6 s growth, fading out as it covers the screen.
     */
    private static final String LASER_BEAM_SOUND = "laser_beam.wav";
    private static final double LASER_BEAM_VOLUME = 0.5;
    private static final String BARRIER_SOUND = "barrier.wav";
    private static final double BARRIER_VOLUME = 0.5;
    /** If a bomb's animation stops early (a new stage starts), its sound fades out over this many seconds instead of cutting off. */
    private static final double BOMB_SOUND_CUT_FADE = 0.12;
    private final BombSound beamSound = new BombSound(LASER_BEAM_SOUND, LASER_BEAM_VOLUME);
    private final BombSound barrierSound = new BombSound(BARRIER_SOUND, BARRIER_VOLUME);

    /**
     * Planet Defense's sounds. The cannon and the aliens fire with the same laser sounds as Extermination.
     * The rest are cut from RUOK's "Action Game/SHMUP SFX Pack" (OpenGameArt, CC0): the march is a short
     * thump from "Explosion3" at four falling pitches, one per formation step (so it speeds up as aliens are
     * shot, like the arcade); the alien and cannon explosions are from "Explosion1" and "Explosion3"; the
     * mystery ship's hum is a looped part of "ToneLoop6" and its hit sound is from "Explosion2".
     */
    private static final String[] MARCH_SOUNDS = {"march_1.wav", "march_2.wav", "march_3.wav", "march_4.wav"};
    private static final double MARCH_VOLUME = 0.5;
    private static final String ALIEN_EXPLODE_SOUND = "alien_explode.wav";
    private static final double ALIEN_EXPLODE_VOLUME = 0.4;
    private static final String CANNON_EXPLODE_SOUND = "cannon_explode.wav";
    private static final double CANNON_EXPLODE_VOLUME = 0.5;
    private static final String MYSTERY_SHIP_SOUND = "mystery_ship.wav";   // loops while the ship crosses
    private static final double MYSTERY_SHIP_VOLUME = 0.25;
    private static final String MYSTERY_HIT_SOUND = "mystery_hit.wav";
    private static final double MYSTERY_HIT_VOLUME = 0.45;
    /** The alien shot's file is quieter than the cannon's, so in Planet Defense it's played louder to come out as loud. */
    private static final double CLASSIC_ALIEN_SHOT_VOLUME = 0.44;
    /** The mystery ship's hum fades out over this many seconds when the ship leaves or is hit. */
    private static final double MYSTERY_FADE = 0.1;
    private SpaceInvadersMechanics classicGame;   // the game the counts below were taken from
    private int lastClassicShots;
    private int lastAlienShots;
    private int lastMarchRounds;
    private int lastAliensDestroyed;
    private int lastMysteriesDestroyed;
    private boolean lastRespawning;
    private javafx.scene.media.MediaPlayer mysteryPlayer;
    private long mysteryFadeAt;                    // System.nanoTime() when the hum started fading, or 0
    private final Map<String, javafx.scene.media.AudioClip> sounds = new java.util.HashMap<>();
    private Extermination soundLevel;   // the level the counts below were taken from
    private int lastShotsFired;
    private int lastRocketsFired;
    private long lastRocketSoundAt;     // System.nanoTime() of the last rocket sound
    private int lastEnemyBulletsFired;
    private long lastEnemyShotSoundAt;  // System.nanoTime() of the last enemy shot sound
    private double lastBeamTimeLeft;     // to hear when a new laser bomb starts
    private double lastBarrierRadius;    // to hear when a new barrier bomb starts


    /**
     * Plays the sound effects for what happened in the level since the last frame (only while playing is true:
     * not paused, not on a menu). Called every frame.
     */
    public void updateSounds(Extermination level, boolean playing) {
        if (level == null) {
            return; // nothing has started yet
        }
        if (soundLevel != level) {
            soundLevel = level;
            lastShotsFired = level.getShotsFired();
            lastRocketsFired = level.getRocketsFired();
            lastEnemyBulletsFired = level.getEnemyBulletsFired();
        }
        int shotsFired = level.getShotsFired();
        int rocketsFired = level.getRocketsFired();
        if (playing && rocketsFired > lastRocketsFired) {
            long now = System.nanoTime();
            if (now - lastRocketSoundAt >= PLAYER_ROCKET_SOUND_GAP * 1e9) {
                playSound(PLAYER_ROCKET_SOUND, PLAYER_ROCKET_VOLUME);
                lastRocketSoundAt = now;
            }
        } else if (playing && shotsFired > lastShotsFired) {
            playSound(PLAYER_SHOT_SOUND, PLAYER_SHOT_VOLUME);
        }
        lastShotsFired = shotsFired;
        lastRocketsFired = rocketsFired;
        int enemyBulletsFired = level.getEnemyBulletsFired();
        if (playing && enemyBulletsFired > lastEnemyBulletsFired) {
            long now = System.nanoTime();
            if (now - lastEnemyShotSoundAt >= ENEMY_SHOT_SOUND_GAP * 1e9) {
                playSound(ENEMY_SHOT_SOUND, ENEMY_SHOT_VOLUME);
                lastEnemyShotSoundAt = now;
            }
        }
        lastEnemyBulletsFired = enemyBulletsFired;
        // The bombs: each sound starts with its animation, pauses with the game, and ends with it
        double beamTimeLeft = level.getBeamTimeLeft();
        updateBombSound(beamSound, beamTimeLeft > lastBeamTimeLeft, beamTimeLeft > 0, playing);
        lastBeamTimeLeft = beamTimeLeft;
        double barrierRadius = level.getBarrierRadius();
        updateBombSound(barrierSound, barrierRadius > 0 && lastBarrierRadius == 0, barrierRadius > 0, playing);
        lastBarrierRadius = barrierRadius;
    }

    /**
     * Plays Planet Defense's sounds for what happened since the last frame (only while playing is true).
     * Called every frame while a game is on screen.
     */
    public void updateClassicSounds(SpaceInvadersMechanics game, boolean playing) {
        if (game == null) {
            return;
        }
        if (classicGame != game) {
            classicGame = game;
            lastClassicShots = game.getShotsFired();
            lastAlienShots = game.getAlienShotsFired();
            lastMarchRounds = game.getMarchRounds();
            lastAliensDestroyed = game.getAliensDestroyed();
            lastMysteriesDestroyed = game.getMysteriesDestroyed();
            lastRespawning = game.isRespawning();
        }
        if (playing) {
            if (game.getShotsFired() > lastClassicShots) {
                playSound(PLAYER_SHOT_SOUND, PLAYER_SHOT_VOLUME);
            }
            if (game.getAlienShotsFired() > lastAlienShots) {
                playSound(ENEMY_SHOT_SOUND, CLASSIC_ALIEN_SHOT_VOLUME);
            }
            if (game.getMarchRounds() > lastMarchRounds) {
                playSound(MARCH_SOUNDS[game.getMarchRounds() % MARCH_SOUNDS.length], MARCH_VOLUME);
            }
            if (game.getAliensDestroyed() > lastAliensDestroyed) {
                playSound(ALIEN_EXPLODE_SOUND, ALIEN_EXPLODE_VOLUME);
            }
            if (game.getMysteriesDestroyed() > lastMysteriesDestroyed) {
                playSound(MYSTERY_HIT_SOUND, MYSTERY_HIT_VOLUME);
            }
            if (game.isRespawning() && !lastRespawning) {
                playSound(CANNON_EXPLODE_SOUND, CANNON_EXPLODE_VOLUME);
            }
        }
        lastClassicShots = game.getShotsFired();
        lastAlienShots = game.getAlienShotsFired();
        lastMarchRounds = game.getMarchRounds();
        lastAliensDestroyed = game.getAliensDestroyed();
        lastMysteriesDestroyed = game.getMysteriesDestroyed();
        lastRespawning = game.isRespawning();
        updateMysteryHum(playing && game.isMysteryActive() && !game.isGameOver());
    }

    /** Keeps the mystery ship's hum looping while it's on screen, fading it out when it goes. */
    private void updateMysteryHum(boolean on) {
        if (mysteryPlayer == null) {
            if (!on || musicFailed.contains(MYSTERY_SHIP_SOUND)) {
                return;
            }
            try {
                java.net.URL file = GameAudio.class.getResource(
                        "/edu/farmingdale/csc311capstone/SpaceInvadersSounds/" + MYSTERY_SHIP_SOUND);
                if (file == null) {
                    musicFailed.add(MYSTERY_SHIP_SOUND);
                    return;
                }
                mysteryPlayer = new javafx.scene.media.MediaPlayer(new javafx.scene.media.Media(file.toExternalForm()));
                mysteryPlayer.setCycleCount(javafx.scene.media.MediaPlayer.INDEFINITE);
                mysteryPlayer.setOnError(() -> musicFailed.add(MYSTERY_SHIP_SOUND));
            } catch (RuntimeException e) {
                musicFailed.add(MYSTERY_SHIP_SOUND); // no sound on this computer; the game goes on without it
                mysteryPlayer = null;
                return;
            }
        }
        javafx.scene.media.MediaPlayer.Status status = mysteryPlayer.getStatus();
        if (on) {
            mysteryFadeAt = 0;
            mysteryPlayer.setVolume(MYSTERY_SHIP_VOLUME);
            if (status != javafx.scene.media.MediaPlayer.Status.PLAYING) {
                mysteryPlayer.play();
            }
        } else if (status == javafx.scene.media.MediaPlayer.Status.PLAYING) {
            long now = System.nanoTime();
            if (mysteryFadeAt == 0) {
                mysteryFadeAt = now;
            }
            double left = 1 - (now - mysteryFadeAt) / (MYSTERY_FADE * 1e9);
            if (left <= 0) {
                mysteryPlayer.stop();
                mysteryFadeAt = 0;
            } else {
                mysteryPlayer.setVolume(MYSTERY_SHIP_VOLUME * left);
            }
        }
    }

    /**
     * A bomb's sound. It uses a MediaPlayer, which (unlike an AudioClip) can pause with the game and fade out,
     * and it's loaded on the first frame so it starts right on cue when the bomb goes off.
     */
    private static final class BombSound {
        final String name;
        final double volume;
        javafx.scene.media.MediaPlayer player;
        boolean on;            // playing along with its animation
        long cutAt;            // System.nanoTime() when the animation stopped early, or 0

        BombSound(String name, double volume) {
            this.name = name;
            this.volume = volume;
        }
    }

    /**
     * Keeps a bomb's sound in step with its animation. Called every frame: started is true on the frame the
     * bomb goes off, animating while it's still on screen, playing while the game isn't paused.
     */
    private void updateBombSound(BombSound sound, boolean started, boolean animating, boolean playing) {
        if (sound.player == null) {
            if (musicFailed.contains(sound.name)) {
                return;
            }
            try {
                java.net.URL file = GameAudio.class.getResource(
                        "/edu/farmingdale/csc311capstone/SpaceInvadersSounds/" + sound.name);
                if (file == null) {
                    musicFailed.add(sound.name);
                    return;
                }
                javafx.scene.media.MediaPlayer player = new javafx.scene.media.MediaPlayer(
                        new javafx.scene.media.Media(file.toExternalForm()));
                player.setOnEndOfMedia(() -> {
                    player.stop(); // back to the start for the next bomb
                    sound.on = false;
                });
                player.setOnError(() -> musicFailed.add(sound.name));
                sound.player = player;
            } catch (RuntimeException e) {
                musicFailed.add(sound.name); // no sound on this computer; the game goes on without it
                return;
            }
        }
        javafx.scene.media.MediaPlayer player = sound.player;
        if (started && playing) {
            player.stop();
            player.setVolume(sound.volume);
            player.play();
            sound.on = true;
            sound.cutAt = 0;
            return;
        }
        if (!sound.on) {
            return;
        }
        if (!animating) {
            // The animation ended. At its normal end the sound has ended too; if it was stopped early, fade out fast
            long now = System.nanoTime();
            if (sound.cutAt == 0) {
                sound.cutAt = now;
            }
            double left = 1 - (now - sound.cutAt) / (BOMB_SOUND_CUT_FADE * 1e9);
            if (left <= 0) {
                player.stop();
                sound.on = false;
            } else {
                player.setVolume(sound.volume * left);
            }
            return;
        }
        javafx.scene.media.MediaPlayer.Status status = player.getStatus();
        if (!playing && status == javafx.scene.media.MediaPlayer.Status.PLAYING) {
            player.pause();
        } else if (playing && status == javafx.scene.media.MediaPlayer.Status.PAUSED) {
            player.play();
        }
    }

    /** Plays a sound effect once (it can overlap itself). Does nothing if sound doesn't work on this computer. */
    private void playSound(String name, double volume) {
        if (musicFailed.contains(name)) {
            return;
        }
        javafx.scene.media.AudioClip clip = sounds.get(name);
        if (clip == null) {
            try {
                java.net.URL sound = GameAudio.class.getResource(
                        "/edu/farmingdale/csc311capstone/SpaceInvadersSounds/" + name);
                if (sound == null) {
                    musicFailed.add(name);
                    return;
                }
                clip = new javafx.scene.media.AudioClip(sound.toExternalForm());
                sounds.put(name, clip);
            } catch (RuntimeException e) {
                musicFailed.add(name); // no sound on this computer; the game goes on without it
                return;
            }
        }
        try {
            clip.play(volume);
        } catch (RuntimeException e) {
            musicFailed.add(name);
        }
    }

    /**
     * Stops every song and sound effect. Called when the game is closed (back to the arcade menu, or its
     * scene is swapped out), so the music doesn't keep playing and stack up when the game is opened again.
     */
    public void stopAll() {
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
            musicPlaying = null;
        }
        if (rumblePlayer != null) {
            rumblePlayer.stop();
            rumblePlayer.dispose();
            rumblePlayer = null;
        }
        for (javafx.scene.media.AudioClip clip : sounds.values()) {
            clip.stop();
        }
        if (mysteryPlayer != null) {
            mysteryPlayer.stop();
            mysteryPlayer.dispose();
            mysteryPlayer = null;
        }
        for (BombSound sound : new BombSound[] {beamSound, barrierSound}) {
            if (sound.player != null) {
                sound.player.stop();
                sound.player.dispose();
                sound.player = null;
            }
            sound.on = false;
        }
    }

    /** Plays the asteroid's rumble at this loudness (0 to 1; 0 stops it), pausing with the game. Called every frame. */
    public void updateRumble(double level, boolean paused) {
        if (level <= 0) {
            if (rumblePlayer != null) {
                rumblePlayer.stop();
                rumblePlayer.dispose();
                rumblePlayer = null;
            }
            return;
        }
        if (rumblePlayer == null) {
            if (musicFailed.contains(RUMBLE_SOUND)) {
                return;
            }
            try {
                java.net.URL sound = GameAudio.class.getResource(
                        "/edu/farmingdale/csc311capstone/SpaceInvadersSounds/" + RUMBLE_SOUND);
                if (sound == null) {
                    musicFailed.add(RUMBLE_SOUND);
                    return;
                }
                rumblePlayer = new javafx.scene.media.MediaPlayer(new javafx.scene.media.Media(sound.toExternalForm()));
                rumblePlayer.setCycleCount(javafx.scene.media.MediaPlayer.INDEFINITE);
            } catch (RuntimeException e) {
                musicFailed.add(RUMBLE_SOUND); // no sound on this computer; the game goes on without it
                rumblePlayer = null;
                return;
            }
        }
        rumblePlayer.setVolume(RUMBLE_VOLUME * level);
        if (paused) {
            rumblePlayer.pause();
        } else if (rumblePlayer.getStatus() != javafx.scene.media.MediaPlayer.Status.PLAYING) {
            rumblePlayer.play();
        }
    }

    /**
     * Starts, switches, pauses, resumes or stops the songs. Called every frame with the song that should be on
     * (TITLE_MUSIC, LEVEL_MUSIC, BOSS_MUSIC or null for none) and how loud it should be (0 to 1, times its normal volume).
     */
    public void updateMusic(String wanted, double level, boolean paused) {
        if (musicPlayer != null && !java.util.Objects.equals(wanted, musicPlaying)) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
            musicPlaying = null;
        }
        if (wanted == null) {
            return;
        }
        if (musicPlayer == null) {
            if (musicFailed.contains(wanted)) {
                return;
            }
            try {
                java.net.URL song = GameAudio.class.getResource(
                        "/edu/farmingdale/csc311capstone/SpaceInvadersSounds/" + wanted);
                if (song == null) {
                    musicFailed.add(wanted);
                    return;
                }
                javafx.scene.media.MediaPlayer player = new javafx.scene.media.MediaPlayer(new javafx.scene.media.Media(song.toExternalForm()));
                if (wanted.equals(BOSS_MUSIC)) {
                    player.setVolume(0); // fades in (below)
                    player.setStopTime(javafx.util.Duration.seconds(BOSS_MUSIC_LOOP_END));
                    player.setOnEndOfMedia(() -> {
                        player.seek(javafx.util.Duration.seconds(BOSS_MUSIC_LOOP_START)); // back to the drop
                        player.play();
                    });
                } else if (wanted.equals(DEFENSE_MUSIC)) {
                    player.setVolume(DEFENSE_MUSIC_VOLUME);
                    player.setStopTime(javafx.util.Duration.seconds(DEFENSE_MUSIC_LOOP_END));
                    player.setOnEndOfMedia(() -> {
                        player.seek(javafx.util.Duration.seconds(DEFENSE_MUSIC_LOOP_START));
                        player.play();
                    });
                } else if (wanted.equals(LEVEL_MUSIC)) {
                    player.setVolume(LEVEL_MUSIC_VOLUME);
                    player.setStopTime(javafx.util.Duration.seconds(LEVEL_MUSIC_LOOP_END));
                    player.setOnEndOfMedia(() -> {
                        player.seek(javafx.util.Duration.seconds(LEVEL_MUSIC_LOOP_START)); // back to the main part
                        player.play();
                    });
                } else {
                    player.setVolume(TITLE_MUSIC_VOLUME);
                    player.setOnEndOfMedia(() -> {
                        player.seek(javafx.util.Duration.ZERO); // the song ends on a full bar, so it starts over in time
                        player.play();
                    });
                }
                player.play();
                musicPlayer = player;
                musicPlaying = wanted;
            } catch (RuntimeException e) {
                musicFailed.add(wanted); // no sound on this computer; the game goes on without it
                musicPlayer = null;
                musicPlaying = null;
            }
            return;
        }
        if (wanted.equals(LEVEL_MUSIC)) {
            musicPlayer.setVolume(LEVEL_MUSIC_VOLUME * level);
        }
        if (wanted.equals(BOSS_MUSIC)) {
            musicPlayer.setVolume(BOSS_MUSIC_VOLUME * level);
        }
        if (wanted.equals(TITLE_MUSIC)) {
            musicPlayer.setVolume(TITLE_MUSIC_VOLUME * level);
            return; // the title song doesn't pause
        }
        if (wanted.equals(DEFENSE_MUSIC)) {
            return; // Planet Defense has no pause, so its song just keeps going
        }
        javafx.scene.media.MediaPlayer.Status status = musicPlayer.getStatus();
        if (paused && status == javafx.scene.media.MediaPlayer.Status.PLAYING) {
            musicPlayer.pause();
        } else if (!paused && status == javafx.scene.media.MediaPlayer.Status.PAUSED) {
            musicPlayer.play();
        }
    }
}
