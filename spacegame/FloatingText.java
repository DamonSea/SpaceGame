package spacegame;

import java.awt.*;

/**
 * Text that floats upward and fades out, like "+10" when you kill an enemy.
 */
public class FloatingText {
    private static final int LIFETIME = 40;

    private final String text;
    private final Color color;
    private final int x;
    private double y;
    private int life = LIFETIME;

    public FloatingText(String text, int centerX, int y, Color color) {
        this.text = text;
        this.x = centerX;
        this.y = y;
        this.color = color;
    }

    public void update() {
        y -= 1;
        life--;
    }

    public boolean isAlive() {
        return life > 0;
    }

    public void draw(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        Composite original = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, life / (float) LIFETIME)));
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        FontMetrics fm = g2d.getFontMetrics();
        g2d.setColor(color);
        g2d.drawString(text, x - fm.stringWidth(text) / 2, (int) y);
        g2d.setComposite(original);
    }
}
