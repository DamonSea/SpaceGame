package spacegame;

import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Plays short sound effects. Each file is read from disk once and kept in
 * memory, so rapid fire doesn't re-read the .wav dozens of times a second.
 */
public class SoundPlayer {

    private static final Map<String, Sound> cache = new HashMap<>();

    private record Sound(AudioFormat format, byte[] data) {}

    public static void play(String resourcePath) {
        Sound sound = load(resourcePath);
        if (sound == null) return;
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(sound.format(), sound.data(), 0, sound.data().length);
            // Free the audio line once the sound finishes so clips don't pile up
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.start();
        } catch (Exception e) {
            System.err.println("Error playing sound: " + resourcePath + " (" + e.getMessage() + ")");
        }
    }

    private static synchronized Sound load(String resourcePath) {
        if (cache.containsKey(resourcePath)) return cache.get(resourcePath);

        Sound sound = null;
        URL url = Assets.find(resourcePath);
        if (url == null) {
            System.err.println("Sound not found: " + resourcePath);
        } else {
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
                sound = new Sound(stream.getFormat(), readAll(stream));
            } catch (Exception e) {
                System.err.println("Could not load sound: " + resourcePath + " (" + e.getMessage() + ")");
            }
        }
        cache.put(resourcePath, sound); // cache failures too, so we don't retry every shot
        return sound;
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }
}
