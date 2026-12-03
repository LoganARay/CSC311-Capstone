package edu.farmingdale.csc311capstone;

import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.media.AudioClip;

import java.util.EnumMap;
import java.util.EnumSet;

/** Short, original one-shot effects with session-wide volume and mute settings. */
public final class ArcadeAudio {
    public enum Cue {
        SELECT, CONFIRM, PADDLE, BRICK, PICKUP, PLACE, BLAST, DEFEAT, DAMAGE, WIN, LOSS
    }

    private static final EnumMap<Cue, AudioClip> CLIPS = new EnumMap<>(Cue.class);
    private static final EnumSet<Cue> UNAVAILABLE = EnumSet.noneOf(Cue.class);
    private static double volume = 0.55;
    private static boolean muted;

    private ArcadeAudio() {}

    public static void play(Cue cue) {
        if (muted || volume == 0 || UNAVAILABLE.contains(cue)) return;
        try {
            AudioClip clip = CLIPS.computeIfAbsent(cue, ArcadeAudio::load);
            if (clip != null) {
                clip.stop();
                clip.play(volume);
            } else {
                UNAVAILABLE.add(cue);
            }
        } catch (RuntimeException | LinkageError unavailable) {
            UNAVAILABLE.add(cue);
        }
    }

    private static AudioClip load(Cue cue) {
        var url = ArcadeAudio.class.getResource("ArcadeSounds/"
                + cue.name().toLowerCase(java.util.Locale.ROOT) + ".wav");
        return url == null ? null : new AudioClip(url.toExternalForm());
    }

    public static void stopAll() {
        for (var clip : CLIPS.values()) {
            try {
                clip.stop();
            } catch (RuntimeException | LinkageError unavailable) {
                // The audio backend may be unavailable during shutdown.
            }
        }
    }

    public static HBox controls() {
        ToggleButton mute = new ToggleButton("Mute");
        mute.setSelected(muted);
        mute.selectedProperty().addListener((property, oldValue, value) -> {
            muted = value;
            if (muted) stopAll();
        });
        Slider level = new Slider(0, 1, volume);
        level.setAccessibleText("Sound effects volume");
        level.setPrefWidth(100);
        level.valueProperty().addListener((property, oldValue, value) -> volume = value.doubleValue());
        HBox controls = new HBox(8, mute, new Label("SFX"), level);
        controls.setAlignment(Pos.CENTER);
        return controls;
    }
}
