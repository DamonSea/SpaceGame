package spacegame;

import java.awt.*;

/**
 * The in-game display: pixel hearts (top-left), wave (top-center),
 * and an arcade-style score counter (top-right).
 */
public final class HUD {

    private static final int HEART_SCALE = 3;
    private static final int BASE_HEARTS = 3; // empty slots are shown up to this many

    private static final String[] HEART = {
            ".##.##.",
            "#######",
            "#######",
            ".#####.",
            "..###..",
            "...#...",
    };
    private static final String[] HEART_SHADE = {   // darker lower half for some depth
            ".......",
            ".......",
            ".......",
            ".#####.",
            "..###..",
            "...#...",
    };
    private static final String[] HEART_SHINE = {
            ".......",
            ".#.....",
            ".......",
    };
    private static final String[] HEART_EMPTY = {
            ".##.##.",
            "#..#..#",
            "#.....#",
            ".#...#.",
            "..#.#..",
            "...#...",
    };
    private static final String[] SHIELD = {
            "#######",
            "#######",
            "#######",
            ".#####.",
            ".#####.",
            "..###..",
            "...#...",
    };

    private static final Color HEART_RED = new Color(235, 50, 70);
    private static final Color HEART_DARK = new Color(170, 20, 45);
    private static final Color EMPTY_GRAY = new Color(80, 80, 105);
    private static final Color SHIELD_BLUE = new Color(80, 170, 255);
    private static final Color WAVE_GRAY = new Color(140, 140, 180);

    private HUD() {}

    public static void draw(Graphics g, int score, int health, boolean shield, int wave) {
        drawHearts(g, health, shield, 12, 12);
        PixelFont.drawCentered(g, "WAVE " + wave, GamePanel.WIDTH / 2, 16, 2, WAVE_GRAY);
        PixelFont.drawRight(g, formatScore(score), GamePanel.WIDTH - 12, 12, 3, Color.WHITE);
    }

    public static String formatScore(int score) {
        return String.format("%06d", score);
    }

    private static void drawHearts(Graphics g, int health, boolean shield, int x, int y) {
        int step = (HEART[0].length() + 2) * HEART_SCALE;
        int slots = Math.max(BASE_HEARTS, health);
        for (int i = 0; i < slots; i++) {
            int hx = x + i * step;
            if (i < health) {
                PixelFont.drawBitmap(g, HEART, hx, y, HEART_SCALE, HEART_RED);
                PixelFont.drawBitmap(g, HEART_SHADE, hx, y, HEART_SCALE, HEART_DARK);
                PixelFont.drawBitmap(g, HEART_SHINE, hx, y, HEART_SCALE, Color.WHITE);
            } else {
                PixelFont.drawBitmap(g, HEART_EMPTY, hx, y, HEART_SCALE, EMPTY_GRAY);
            }
        }
        if (shield) {
            PixelFont.drawBitmap(g, SHIELD, x + slots * step + 2, y - 1, HEART_SCALE, SHIELD_BLUE);
        }
    }
}
