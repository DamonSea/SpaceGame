package spacegame;

import javax.sound.sampled.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Plays the soundtrack: each song plays once, then the next one starts,
 * going around the list forever. M toggles the music on and off.
 */
public class MusicPlayer {

    private static final float VOLUME_DB = -6f; // a bit quieter than the sound effects

    private final List<Clip> tracks = new ArrayList<>();
    private int current = 0;
    private boolean muted = false;

    public MusicPlayer(String... resourcePaths) {
        for (String path : resourcePaths) {
            Clip clip = load(path);
            if (clip != null) addTrack(clip);
        }
    }

    // For tests: use clips that are already open
    MusicPlayer(List<Clip> clips) {
        for (Clip clip : clips) addTrack(clip);
    }

    private void addTrack(Clip clip) {
        // When a song reaches its end on its own, move on to the next one.
        // (Stopping it to mute also fires STOP, so only advance if it really finished.)
        clip.addLineListener(event -> {
            if (event.getType() == LineEvent.Type.STOP && !muted && reachedEnd(clip)) {
                playNext();
            }
        });
        tracks.add(clip);
    }

    private Clip load(String path) {
        URL url = Assets.find(path);
        if (url == null) {
            System.err.println("Music not found: " + path);
            return null;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), VOLUME_DB));
            }
            return clip;
        } catch (Exception e) {
            System.err.println("Could not load music: " + path + " (" + e.getMessage() + ")");
            return null;
        }
    }

    private static boolean reachedEnd(Clip clip) {
        return clip.getFramePosition() >= clip.getFrameLength() - 1;
    }

    public void play() {
        if (tracks.isEmpty() || muted) return;
        Clip clip = tracks.get(current);
        if (tracks.size() == 1) {
            clip.loop(Clip.LOOP_CONTINUOUSLY); // only one song: just loop it
        } else {
            clip.start();
        }
    }

    private synchronized void playNext() {
        current = (current + 1) % tracks.size();
        Clip next = tracks.get(current);
        next.setFramePosition(0);
        next.start();
    }

    public synchronized void toggleMute() {
        muted = !muted;
        if (tracks.isEmpty()) return;
        Clip clip = tracks.get(current);
        if (muted) {
            clip.stop();              // pauses where it is
        } else {
            if (reachedEnd(clip) && tracks.size() > 1) playNext(); // it had just finished
            else play();              // picks up from the same spot
        }
    }

    public boolean isMuted() {
        return muted;
    }

    // Which song is playing right now (0 = the first one passed in)
    public int currentTrack() {
        return current;
    }
}
