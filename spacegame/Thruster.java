package spacegame;

import java.awt.*;
import java.util.Random;

/**
 * The flickering engine flame under the ship. Drawn on the same 2x2 pixel
 * grid as the ship sprite so it looks like part of the art.
 */
public final class Thruster {

    public enum Style {
        ORANGE ("ORANGE",  new Color(255, 110, 20),  new Color(255, 225, 90)),
        BLUE   ("BLUE",    new Color(40, 120, 255),  new Color(160, 230, 255)),
        GREEN  ("GREEN",   new Color(30, 210, 80),   new Color(190, 255, 170)),
        PINK   ("PINK",    new Color(255, 60, 180),  new Color(255, 195, 240)),
        PURPLE ("PURPLE",  new Color(150, 60, 255),  new Color(220, 190, 255)),
        RAINBOW("RAINBOW", null, null),
        OFF    ("OFF",     null, null);

        public final String label;
        public final Color outer;   // edge of the flame
        public final Color inner;   // hot core

        Style(String label, Color outer, Color inner) {
            this.label = label;
            this.outer = outer;
            this.inner = inner;
        }

        // Color used for the swatch on the Options screen
        public Color swatch(int frame) {
            if (this == RAINBOW) return Color.getHSBColor((frame % 120) / 120f, 0.8f, 1f);
            return outer;
        }
    }

    // Where the engine is in the 64x64 ship image: center of the gap between
    // the wings, just under the hull
    private static final int NOZZLE_X = 32;
    private static final int NOZZLE_Y = 44;

    private static final Random RANDOM = new Random();

    private Thruster() {}

    /**
     * @param shipX  left edge of the ship image as drawn
     * @param shipY  top edge of the ship image as drawn
     * @param scale  1 in game, 2 for the big menu ship
     * @param frame  animation counter (drives flicker and rainbow)
     */
    public static void draw(Graphics g, Style style, int shipX, int shipY, int scale, int frame) {
        if (style == Style.OFF) return;

        Color outer = style.outer, inner = style.inner;
        if (style == Style.RAINBOW) {
            float hue = (frame % 60) / 60f;
            outer = Color.getHSBColor(hue, 1f, 1f);
            inner = Color.getHSBColor(hue, 0.3f, 1f);
        }

        int p = 2 * scale;                       // one "art pixel"
        int cx = shipX + NOZZLE_X * scale;       // nozzle center
        int top = shipY + NOZZLE_Y * scale;
        int length = 6 + RANDOM.nextInt(4);      // 6-9 art pixels, flickers each frame

        // soft glow around the base of the flame
        g.setColor(new Color(outer.getRed(), outer.getGreen(), outer.getBlue(), 60));
        g.fillRect(cx - 3 * p, top, 6 * p, 4 * p);

        for (int i = 0; i < length; i++) {
            int y = top + i * p;
            float t = i / (float) length;        // 0 at the nozzle, 1 at the tip

            // colored flame: wide at the base, narrowing to a tip
            g.setColor(outer);
            if (t < 0.45f) g.fillRect(cx - 2 * p, y, 4 * p, p);
            else if (t < 0.8f) g.fillRect(cx - p, y, 2 * p, p);
            else g.fillRect(cx - p / 2, y, p, p);

            // white-hot core near the nozzle
            if (t < 0.35f) {
                g.setColor(inner);
                g.fillRect(cx - p, y, 2 * p, p);
            }
        }
    }
}
