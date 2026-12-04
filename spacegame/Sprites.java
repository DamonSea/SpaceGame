package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Cuts the angry guy sprite sheet into frames and makes a recolored set
 * for each enemy type, plus a white "just got hit" version of each.
 * Only the red parts of the face are recolored, so the yellow eyes,
 * white teeth and dark details stay the same.
 */
public final class Sprites {

    private static final int CELL = 64; // Cell size in the sprite sheet

    private final Map<EnemyType, BufferedImage[]> normal = new EnumMap<>(EnemyType.class);
    private final Map<EnemyType, BufferedImage[]> flash = new EnumMap<>(EnemyType.class);
    private final Random random = new Random();

    public Sprites(BufferedImage sheet) {
        if (sheet == null) return;

        int cols = sheet.getWidth() / CELL;
        int rows = sheet.getHeight() / CELL;
        BufferedImage[] cells = new BufferedImage[cols * rows];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = copy(sheet.getSubimage((i % cols) * CELL, (i / cols) * CELL, CELL, CELL));
        }

        for (EnemyType type : EnemyType.values()) {
            BufferedImage[] colored = new BufferedImage[cells.length];
            BufferedImage[] white = new BufferedImage[cells.length];
            for (int i = 0; i < cells.length; i++) {
                colored[i] = type.hue < 0 ? cells[i] : recolor(cells[i], type.hue);
                white[i] = whiteSilhouette(cells[i]);
            }
            normal.put(type, colored);
            flash.put(type, white);
        }
    }

    public boolean isLoaded() {
        return !normal.isEmpty();
    }

    // Pick a random frame index for an enemy to use for its whole life
    public int randomFrame() {
        BufferedImage[] any = normal.get(EnemyType.BASIC);
        return any == null ? 0 : random.nextInt(any.length);
    }

    public BufferedImage get(EnemyType type, int frame, boolean hitFlash) {
        BufferedImage[] set = (hitFlash ? flash : normal).get(type);
        return set == null ? null : set[frame % set.length];
    }

    // ------------------------------------------------------------------

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    // Swap the hue of red pixels to newHue, keeping their brightness
    private static BufferedImage recolor(BufferedImage src, float newHue) {
        BufferedImage out = copy(src);
        float[] hsb = new float[3];
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int argb = out.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) continue;
                int r = (argb >> 16) & 0xFF, gr = (argb >> 8) & 0xFF, b = argb & 0xFF;
                Color.RGBtoHSB(r, gr, b, hsb);
                boolean isRed = (hsb[0] < 0.05f || hsb[0] > 0.95f) && hsb[1] > 0.35f;
                if (!isRed) continue;
                int rgb = Color.HSBtoRGB(newHue, hsb[1], hsb[2]) & 0xFFFFFF;
                out.setRGB(x, y, (a << 24) | rgb);
            }
        }
        return out;
    }

    // Same shape, solid white (used for a quick flash when a tank gets hit)
    private static BufferedImage whiteSilhouette(BufferedImage src) {
        BufferedImage out = copy(src);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int a = (out.getRGB(x, y) >>> 24) & 0xFF;
                if (a != 0) out.setRGB(x, y, (a << 24) | 0xFFFFFF);
            }
        }
        return out;
    }
}
