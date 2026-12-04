package spacegame;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;

/**
 * Finds game files (images, sounds) the same way every time:
 * first on the classpath (works inside IntelliJ and inside a .jar),
 * then as a plain file relative to the folder the game was launched from.
 */
public final class Assets {

    private Assets() {}

    // Returns a URL for the asset, or null if it can't be found anywhere
    public static URL find(String path) {
        String clean = path.startsWith("/") ? path.substring(1) : path;

        URL url = Assets.class.getResource("/" + clean);
        if (url != null) return url;

        File file = new File(clean);
        if (file.exists()) {
            try {
                return file.toURI().toURL();
            } catch (MalformedURLException ignored) {}
        }
        return null;
    }

    // Loads an image, or returns null (the game falls back to plain shapes)
    public static BufferedImage loadImage(String path) {
        URL url = find(path);
        if (url == null) {
            System.err.println("Image not found: " + path);
            return null;
        }
        try {
            return ImageIO.read(url);
        } catch (IOException e) {
            System.err.println("Could not read image: " + path);
            return null;
        }
    }
}
