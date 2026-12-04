package edu.farmingdale.csc311capstone.SpaceInvaders.audio;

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
    private final Map<String, javafx.scene.media.AudioClip> sounds = new java.util.HashMap<>();
    private Extermination soundLevel;   // the level the counts below were taken from
    private int lastShotsFired;
    private int lastRocketsFired;
    private long lastRocketSoundAt;     // System.nanoTime() of the last rocket sound
    private int lastEnemyBulletsFired;
    private long lastEnemyShotSoundAt;  // System.nanoTime() of the last enemy shot sound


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
        javafx.scene.media.MediaPlayer.Status status = musicPlayer.getStatus();
        if (paused && status == javafx.scene.media.MediaPlayer.Status.PLAYING) {
            musicPlayer.pause();
        } else if (!paused && status == javafx.scene.media.MediaPlayer.Status.PAUSED) {
            musicPlayer.play();
        }
    }
}
