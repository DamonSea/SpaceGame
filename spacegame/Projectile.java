package spacegame;

import java.awt.*;

/**
 * A bullet. Used for both the player's shots and enemy shots.
 * Player shots are drawn as pixel-art laser bolts (or plain rectangles,
 * if "SHOTS: CLASSIC" is picked in Options); enemy shots are small pixel orbs.
 */
public class Projectile implements GameObject {

    public static final double PLAYER_SPEED = 10;

    // Pixel bolt: 3 x 7 "art pixels" of 2x2 screen pixels, same grid as the sprites
    private static final int ART = 2;
    public static final int BOLT_WIDTH = 3 * ART;
    public static final int BOLT_HEIGHT = 7 * ART;
    // Classic rectangle shot
    public static final int CLASSIC_WIDTH = 5;
    public static final int CLASSIC_HEIGHT = 10;

    // C = white-hot core, O = shot color, D = darker tail
    private static final String[] BOLT = {
            ".C.",
            "OCO",
            "OCO",
            "OCO",
            ".O.",
            ".D.",
            ".D.",
    };
    // Empty cells touching the bolt (above, below, left, right), worked out once
    private static final int[][] HALO = halo(BOLT);

    private static int[][] halo(String[] shape) {
        java.util.List<int[]> cells = new java.util.ArrayList<>();
        int rows = shape.length, cols = shape[0].length();
        for (int r = -1; r <= rows; r++) {
            for (int c = -1; c <= cols; c++) {
                if (filled(shape, r, c)) continue;
                if (filled(shape, r - 1, c) || filled(shape, r + 1, c)
                        || filled(shape, r, c - 1) || filled(shape, r, c + 1)) {
                    cells.add(new int[]{c, r});
                }
            }
        }
        return cells.toArray(new int[0][]);
    }

    private static boolean filled(String[] shape, int r, int c) {
        return r >= 0 && r < shape.length && c >= 0 && c < shape[r].length() && shape[r].charAt(c) != '.';
    }

    // Enemy orb: O = orange edge, C = yellow core
    private static final String[] ORB = {
            ".OO.",
            "OCCO",
            "OCCO",
            ".OO.",
    };
    private static final Color ORB_EDGE = new Color(255, 120, 0);
    private static final Color ORB_CORE = new Color(255, 230, 120);

    public enum Style { PIXEL, CLASSIC }

    // Colors you can pick for your shots in Options
    public enum ShotColor {
        GREEN     ("GREEN",      new Color(60, 255, 90)),
        LIGHT_BLUE("LIGHT BLUE", new Color(110, 200, 255)),
        PINK      ("PINK",       new Color(255, 100, 210)),
        GOLD      ("GOLD",       new Color(255, 210, 40)),
        RED       ("RED",        new Color(255, 70, 70)),
        PURPLE    ("PURPLE",     new Color(180, 110, 255));

        public final String label;
        public final Color color;

        ShotColor(String label, Color color) {
            this.label = label;
            this.color = color;
        }
    }

    private double x, y;
    private final double dx, dy;
    private final int width, height;
    private final Color color;
    private final boolean fromPlayer;
    private final Style style;
    private boolean active = true;

    public Projectile(double x, double y, double dx, double dy,
                      int width, int height, Color color, boolean fromPlayer) {
        this(x, y, dx, dy, width, height, color, fromPlayer, Style.PIXEL);
    }

    private Projectile(double x, double y, double dx, double dy, int width, int height,
                       Color color, boolean fromPlayer, Style style) {
        this.x = x;
        this.y = y;
        this.dx = dx;
        this.dy = dy;
        this.width = width;
        this.height = height;
        this.color = color;
        this.fromPlayer = fromPlayer;
        this.style = style;
    }

    // A player shot centered on (centerX, top), in the style and color picked in Options
    public static Projectile playerShot(int centerX, int top, double dx, Style style, ShotColor shotColor) {
        int w = style == Style.PIXEL ? BOLT_WIDTH : CLASSIC_WIDTH;
        int h = style == Style.PIXEL ? BOLT_HEIGHT : CLASSIC_HEIGHT;
        return new Projectile(centerX - w / 2.0, top, dx, -PLAYER_SPEED, w, h, shotColor.color, true, style);
    }

    @Override
    public void update() {
        x += dx;
        y += dy;
        if (y + height < 0 || y > GamePanel.HEIGHT || x + width < 0 || x > GamePanel.WIDTH) {
            active = false;
        }
    }

    @Override
    public void draw(Graphics g) {
        if (fromPlayer) {
            if (style == Style.PIXEL) drawBolt(g, (int) x, (int) y, color);
            else drawClassic(g, (int) x, (int) y, color);
        } else {
            drawOrb(g, (int) x, (int) y);
        }
    }

    // Pixel-art laser bolt with a soft glow; top-left at (x, y)
    public static void drawBolt(Graphics g, int x, int y, Color color) {
        Color core = mix(color, Color.WHITE, 0.75f);
        Color tail = mix(color, Color.BLACK, 0.45f);
        // Soft halo: one art pixel around the bolt's shape (not a box)
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 70));
        for (int[] h : HALO) g.fillRect(x + h[0] * ART, y + h[1] * ART, ART, ART);
        for (int r = 0; r < BOLT.length; r++) {
            for (int c = 0; c < BOLT[r].length(); c++) {
                char ch = BOLT[r].charAt(c);
                if (ch == '.') continue;
                g.setColor(ch == 'C' ? core : ch == 'O' ? color : tail);
                g.fillRect(x + c * ART, y + r * ART, ART, ART);
            }
        }
    }

    // The original plain rectangle shot
    public static void drawClassic(Graphics g, int x, int y, Color color) {
        g.setColor(color);
        g.fillRect(x, y, CLASSIC_WIDTH, CLASSIC_HEIGHT);
    }

    private void drawOrb(Graphics g, int x, int y) {
        int px = width / 4; // the orb is 4 art pixels across, sized to the bullet
        for (int r = 0; r < ORB.length; r++) {
            for (int c = 0; c < ORB[r].length(); c++) {
                char ch = ORB[r].charAt(c);
                if (ch == '.') continue;
                g.setColor(ch == 'C' ? ORB_CORE : ORB_EDGE);
                g.fillRect(x + c * px, y + r * px, px, px);
            }
        }
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public boolean isActive() { return active; }
    public void hide() { active = false; }
    public boolean isFromPlayer() { return fromPlayer; }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }
}
