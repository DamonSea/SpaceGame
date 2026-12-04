package spacegame;

import javax.sound.sampled.*;
import java.net.URL;

public class SoundPlayer {

    public static void play(String resourcePath) {
        URL url = Assets.find(resourcePath);
        if (url == null) {
            System.err.println("Sound not found: " + resourcePath);
            return;
        }
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(url);
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            // Free the audio line once the sound finishes so clips don't pile up
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.start();
        } catch (Exception e) {
            System.err.println("Error playing sound: " + resourcePath + " (" + e.getMessage() + ")");
        }
    }
}
