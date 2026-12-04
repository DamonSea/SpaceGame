package spacegame;

import java.awt.*;

/**
 * A bullet. Used for both the player's shots and enemy shots.
 */
public class Projectile implements GameObject {

    // Player bullet size and speed
    public static final int WIDTH = 5;
    public static final int HEIGHT = 10;
    public static final double PLAYER_SPEED = 10;

    private double x, y;
    private final double dx, dy;
    private final int width, height;
    private final Color color;
    private final boolean fromPlayer;
    private boolean active = true;

    public Projectile(double x, double y, double dx, double dy,
                      int width, int height, Color color, boolean fromPlayer) {
        this.x = x;
        this.y = y;
        this.dx = dx;
        this.dy = dy;
        this.width = width;
        this.height = height;
        this.color = color;
        this.fromPlayer = fromPlayer;
    }

    // A standard green player shot, centered on (centerX, top)
    public static Projectile playerShot(int centerX, int top, double dx) {
        return new Projectile(centerX - WIDTH / 2.0, top, dx, -PLAYER_SPEED,
                WIDTH, HEIGHT, Color.GREEN, true);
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
        g.setColor(color);
        if (fromPlayer) {
            g.fillRect((int) x, (int) y, width, height);
        } else {
            g.fillOval((int) x, (int) y, width, height);
        }
    }

    public boolean isActive() { return active; }
    public void hide() { active = false; }
    public boolean isFromPlayer() { return fromPlayer; }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }
}
