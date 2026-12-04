package spacegame;

import javax.sound.sampled.*;
import java.net.URL;

/**
 * Loops the background music. M toggles it on and off.
 */
public class MusicPlayer {

    private static final float VOLUME_DB = -6f; // a bit quieter than the sound effects

    private Clip clip;
    private boolean muted = false;

    public MusicPlayer(String resourcePath) {
        URL url = Assets.find(resourcePath);
        if (url == null) {
            System.err.println("Music not found: " + resourcePath);
            return;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            clip = AudioSystem.getClip();
            clip.open(stream);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), VOLUME_DB));
            }
        } catch (Exception e) {
            System.err.println("Could not load music: " + e.getMessage());
            clip = null;
        }
    }

    public void play() {
        if (clip == null || muted) return;
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public void toggleMute() {
        muted = !muted;
        if (clip == null) return;
        if (muted) clip.stop();
        else clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public boolean isMuted() {
        return muted;
    }
}
