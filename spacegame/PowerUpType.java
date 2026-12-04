package spacegame;

import java.awt.Color;

/**
 * Power-ups that enemies sometimes drop.
 *
 * duration  how long it lasts in frames (0 = instant / until used)
 * weight    how often it drops compared to the others
 */
public enum PowerUpType {
    RAPID ("Rapid Fire", "R", new Color(255, 215, 0),   500, 3),
    SPREAD("Spread Shot", "S", new Color(255, 80, 220),  500, 3),
    SHIELD("Shield",      "O", new Color(80, 170, 255),  0,   2),
    HEART ("Extra Heart", "♥", new Color(255, 90, 110), 0, 2);

    public final String displayName;
    public final String symbol;
    public final Color color;
    public final int duration;
    public final int weight;

    PowerUpType(String displayName, String symbol, Color color, int duration, int weight) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.color = color;
        this.duration = duration;
        this.weight = weight;
    }
}
