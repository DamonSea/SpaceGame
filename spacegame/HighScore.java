package spacegame;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Saves the best score to a small file in your home folder
 * (~/.starfire/highscore.txt) so it survives closing the game.
 */
public final class HighScore {

    private static final Path FILE = Paths.get(System.getProperty("user.home"), ".starfire", "highscore.txt");

    private int best;

    public HighScore() {
        try {
            if (Files.exists(FILE)) {
                best = Integer.parseInt(Files.readString(FILE, StandardCharsets.UTF_8).trim());
            }
        } catch (IOException | NumberFormatException e) {
            best = 0; // missing or unreadable file: start fresh
        }
    }

    public int get() {
        return best;
    }

    // Records a finished game's score. Returns true if it's a new best.
    public boolean submit(int score) {
        if (score <= best) return false;
        best = score;
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, Integer.toString(best), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save high score: " + e.getMessage());
        }
        return true;
    }
}
