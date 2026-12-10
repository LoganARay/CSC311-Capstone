package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.MediaFiles;
import edu.farmingdale.csc311capstone.ArcadeAudio;
import javafx.scene.media.AudioClip;
import javafx.scene.media.MediaPlayer;
import java.util.EnumMap;

final class BombermanAudio implements AutoCloseable {
    private static boolean musicEnabled=true, effectsEnabled=true;
    private static double musicVolume=.25, effectsVolume=.55;
    private final EnumMap<ArcadeAudio.Cue,AudioClip> clips=new EnumMap<>(ArcadeAudio.Cue.class);
    private MediaPlayer music;
    private boolean wanted, closed;
    void play(ArcadeAudio.Cue cue) {
        if(closed || !effectsEnabled) return;
        try {
            AudioClip clip=clips.computeIfAbsent(cue,c -> {
                var url=getClass().getResource("/edu/farmingdale/csc311capstone/ArcadeSounds/"+c.name().toLowerCase(java.util.Locale.ROOT)+".wav");
                return url==null?null:new AudioClip(url.toExternalForm());
            });
            if(clip!=null) { clip.stop(); clip.play(effectsVolume); }
        } catch(RuntimeException | LinkageError ignored) { }
    }
    void music(boolean active) { wanted=active; syncMusic(); }
    private void syncMusic() {
        if(closed) return;
        try {
            if(music==null && wanted && musicEnabled) {
                var url=getClass().getResource("/edu/farmingdale/csc311capstone/BombermanArt/menu-loop.wav");
                if(url==null) return;
                music=new MediaPlayer(MediaFiles.open(url)); music.setCycleCount(MediaPlayer.INDEFINITE);
            }
            if(music!=null) { music.setVolume(musicVolume); if(wanted && musicEnabled) music.play(); else music.pause(); }
        } catch(RuntimeException | LinkageError ignored) { }
    }
    boolean musicEnabled(){return musicEnabled;} boolean effectsEnabled(){return effectsEnabled;}
    double musicVolume(){return musicVolume;} double effectsVolume(){return effectsVolume;}
    void setMusicEnabled(boolean value){musicEnabled=value;syncMusic();}
    void setMusicVolume(double value){musicVolume=value;syncMusic();}
    void setEffectsVolume(double value){effectsVolume=value;}
    void setEffectsEnabled(boolean value){effectsEnabled=value;if(!value) clips.values().forEach(AudioClip::stop);}
    public void close(){closed=true;clips.values().forEach(AudioClip::stop);if(music!=null){music.stop();music.dispose();music=null;}}
}
