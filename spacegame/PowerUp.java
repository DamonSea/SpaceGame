package spacegame;

import java.awt.*;

/**
 * A power-up pickup that drifts down the screen until you grab it.
 */
public class PowerUp implements GameObject {
    public static final int SIZE = 24;
    private static final double FALL_SPEED = 1.6;

    private final PowerUpType type;
    private final double x;
    private double y;
    private int age = 0;

    public PowerUp(PowerUpType type, int centerX, int centerY) {
        this.type = type;
        this.x = Math.max(0, Math.min(GamePanel.WIDTH - SIZE, centerX - SIZE / 2.0));
        this.y = centerY - SIZE / 2.0;
    }

    @Override
    public void update() {
        age++;
        y += FALL_SPEED;
    }

    public boolean isOffScreen() {
        return y > GamePanel.HEIGHT;
    }

    public PowerUpType getType() {
        return type;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, SIZE, SIZE);
    }

    @Override
    public void draw(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Pulsing glow so it stands out from enemies
        int pulse = (int) (4 + 3 * Math.sin(age * 0.2));
        Color c = type.color;
        g2d.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 70));
        g2d.fillOval((int) x - pulse, (int) y - pulse, SIZE + pulse * 2, SIZE + pulse * 2);

        g2d.setColor(Color.BLACK);
        g2d.fillOval((int) x, (int) y, SIZE, SIZE);
        g2d.setColor(c);
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.drawOval((int) x, (int) y, SIZE, SIZE);

        g2d.setFont(new Font("Dialog", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(type.symbol, (int) x + (SIZE - fm.stringWidth(type.symbol)) / 2,
                (int) y + (SIZE + fm.getAscent() - fm.getDescent()) / 2);

        g2d.setStroke(new BasicStroke(1f));
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
    }
}
