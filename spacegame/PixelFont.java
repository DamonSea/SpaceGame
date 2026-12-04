package spacegame;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * A tiny 5x7 pixel font drawn with rectangles, so all the game's text
 * matches the pixel art. Each glyph is 7 rows of 5 characters ('#' = filled).
 * Lowercase letters are drawn as uppercase.
 */
public final class PixelFont {

    public static final int GLYPH_W = 5;
    public static final int GLYPH_H = 7;

    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    private static void def(char c, String... rows) {
        GLYPHS.put(c, rows);
    }

    static {
        def('A', ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        def('B', "####.", "#...#", "#...#", "####.", "#...#", "#...#", "####.");
        def('C', ".###.", "#...#", "#....", "#....", "#....", "#...#", ".###.");
        def('D', "####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####.");
        def('E', "#####", "#....", "#....", "####.", "#....", "#....", "#####");
        def('F', "#####", "#....", "#....", "####.", "#....", "#....", "#....");
        def('G', ".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".####");
        def('H', "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        def('I', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####");
        def('J', "..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##..");
        def('K', "#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#");
        def('L', "#....", "#....", "#....", "#....", "#....", "#....", "#####");
        def('M', "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#");
        def('N', "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#");
        def('O', ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        def('P', "####.", "#...#", "#...#", "####.", "#....", "#....", "#....");
        def('Q', ".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#");
        def('R', "####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#");
        def('S', ".####", "#....", "#....", ".###.", "....#", "....#", "####.");
        def('T', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..");
        def('U', "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        def('V', "#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#..");
        def('W', "#...#", "#...#", "#...#", "#.#.#", "#.#.#", "#.#.#", ".#.#.");
        def('X', "#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#");
        def('Y', "#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#..");
        def('Z', "#####", "....#", "...#.", "..#..", ".#...", "#....", "#####");
        def('0', ".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###.");
        def('1', "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###.");
        def('2', ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####");
        def('3', "#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###.");
        def('4', "...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#.");
        def('5', "#####", "#....", "####.", "....#", "....#", "#...#", ".###.");
        def('6', "..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###.");
        def('7', "#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#...");
        def('8', ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.");
        def('9', ".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##..");
        def(' ', ".....", ".....", ".....", ".....", ".....", ".....", ".....");
        def('!', "..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#..");
        def(':', ".....", "..#..", ".....", ".....", ".....", "..#..", ".....");
        def('-', ".....", ".....", ".....", "#####", ".....", ".....", ".....");
        def('+', ".....", "..#..", "..#..", "#####", "..#..", "..#..", ".....");
        def('.', ".....", ".....", ".....", ".....", ".....", ".....", "..#..");
        def('/', "....#", "....#", "...#.", "..#..", ".#...", "#....", "#....");
        def('\'', "..#..", "..#..", ".....", ".....", ".....", ".....", ".....");
        def('←', ".....", "..#..", ".#...", "#####", ".#...", "..#..", "....."); // ←
        def('→', ".....", "..#..", "...#.", "#####", "...#.", "..#..", "....."); // →
        def('↑', "..#..", ".###.", "#.#.#", "..#..", "..#..", "..#..", "....."); // ↑
        def('↓', ".....", "..#..", "..#..", "..#..", "#.#.#", ".###.", "..#.."); // ↓
        def('♥', ".....", ".#.#.", "#####", "#####", ".###.", "..#..", "....."); // ♥
    }

    private PixelFont() {}

    // Width in pixels of text drawn at this scale
    public static int width(String text, int scale) {
        if (text.isEmpty()) return 0;
        return text.length() * (GLYPH_W + 1) * scale - scale;
    }

    public static int height(int scale) {
        return GLYPH_H * scale;
    }

    // Draws text with its top-left corner at (x, y)
    public static void draw(Graphics g, String text, int x, int y, int scale, Color color) {
        drawGradient(g, text, x, y, scale, color, color);
    }

    public static void drawCentered(Graphics g, String text, int centerX, int y, int scale, Color color) {
        draw(g, text, centerX - width(text, scale) / 2, y, scale, color);
    }

    public static void drawRight(Graphics g, String text, int rightX, int y, int scale, Color color) {
        draw(g, text, rightX - width(text, scale), y, scale, color);
    }

    // Each row of pixels blends from the top color to the bottom color
    public static void drawGradient(Graphics g, String text, int x, int y, int scale, Color top, Color bottom) {
        Color[] rowColors = new Color[GLYPH_H];
        for (int r = 0; r < GLYPH_H; r++) {
            float t = r / (float) (GLYPH_H - 1);
            rowColors[r] = new Color(
                    Math.round(top.getRed() + (bottom.getRed() - top.getRed()) * t),
                    Math.round(top.getGreen() + (bottom.getGreen() - top.getGreen()) * t),
                    Math.round(top.getBlue() + (bottom.getBlue() - top.getBlue()) * t),
                    Math.round(top.getAlpha() + (bottom.getAlpha() - top.getAlpha()) * t));
        }

        int cx = x;
        for (char ch : text.toUpperCase().toCharArray()) {
            String[] rows = GLYPHS.getOrDefault(ch, GLYPHS.get(' '));
            for (int r = 0; r < GLYPH_H; r++) {
                g.setColor(rowColors[r]);
                for (int c = 0; c < GLYPH_W; c++) {
                    if (rows[r].charAt(c) == '#') {
                        g.fillRect(cx + c * scale, y + r * scale, scale, scale);
                    }
                }
            }
            cx += (GLYPH_W + 1) * scale;
        }
    }

    // Draw a bitmap (same '#' format, any size) at a scale, e.g. HUD icons
    public static void drawBitmap(Graphics g, String[] rows, int x, int y, int scale, Color color) {
        g.setColor(color);
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') {
                    g.fillRect(x + c * scale, y + r * scale, scale, scale);
                }
            }
        }
    }
}
