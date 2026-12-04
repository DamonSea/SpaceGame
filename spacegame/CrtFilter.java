package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * A retro CRT TV look: dark scanlines, a faint RGB phosphor pattern,
 * and darker rounded corners. Built once as an overlay image and drawn
 * on top of each frame, so it costs almost nothing.
 */
public final class CrtFilter {

    private final BufferedImage overlay;

    public CrtFilter(int width, int height) {
        overlay = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = overlay.createGraphics();

        // Scanlines: every other row is darkened
        g.setColor(new Color(0, 0, 0, 90));
        for (int y = 0; y < height; y += 2) {
            g.fillRect(0, y, width, 1);
        }

        // Faint vertical RGB stripes, like the phosphors on an old screen
        Color[] phosphor = {
                new Color(255, 0, 0, 10),
                new Color(0, 255, 0, 10),
                new Color(0, 0, 255, 10),
        };
        for (int x = 0; x < width; x++) {
            g.setColor(phosphor[x % 3]);
            g.fillRect(x, 0, 1, height);
        }

        // Vignette: darker toward the edges and corners
        float radius = (float) Math.hypot(width / 2.0, height / 2.0);
        RadialGradientPaint vignette = new RadialGradientPaint(
                new Point(width / 2, height / 2), radius,
                new float[]{0f, 0.65f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 40), new Color(0, 0, 0, 190)});
        g.setPaint(vignette);
        g.fillRect(0, 0, width, height);

        g.dispose();
    }

    public void draw(Graphics g) {
        g.drawImage(overlay, 0, 0, null);
    }
}
