package spacegame;

import java.awt.Color;

/**
 * The ways to play. Each mode keeps its own high score.
 *
 * spawnScale  multiplies how often enemies appear (Defense is a bit calmer,
 *             since every enemy you miss costs a heart)
 */
public enum GameMode {
    CLASSIC("CLASSIC", "SURVIVE THE WAVES", "highscore.txt", 1.0, new Color(255, 215, 0)),
    DEFENSE("DEFENSE", "DON'T LET ANY PASS", "highscore-defense.txt", 0.85, new Color(90, 200, 255));

    public final String label;
    public final String tagline;
    public final String highScoreFile;
    public final double spawnScale;
    public final Color color;

    GameMode(String label, String tagline, String highScoreFile, double spawnScale, Color color) {
        this.label = label;
        this.tagline = tagline;
        this.highScoreFile = highScoreFile;
        this.spawnScale = spawnScale;
        this.color = color;
    }

    public GameMode next(int dir) {
        GameMode[] all = values();
        return all[(ordinal() + dir + all.length) % all.length];
    }
}
