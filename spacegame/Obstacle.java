package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * An enemy. How it moves and how tough it is depends on its EnemyType.
 */
public class Obstacle implements GameObject {

    // Size of a normal enemy (matches the 64x64 cells in the sprite sheet)
    public static final int WIDTH = 64;
    public static final int HEIGHT = 64;
    public static final double BASE_SPEED = 3; // Downward speed on wave 1

    private static final double ZIGZAG_AMPLITUDE = 60;
    private static final double ZIGZAG_FREQUENCY = 0.05;
    private static final int SHOOT_INTERVAL = 90; // frames between Shooter shots
    private static final int HIT_FLASH_FRAMES = 4;

    private final EnemyType type;
    private final Sprites sprites;
    private final int frame;          // which face from the sprite sheet
    private final int size;
    private final double speed;

    private double x, y;
    private double baseX;             // zigzag center line
    private double dx;                // sideways drift (Minis)
    private int age = 0;
    private int health;
    private int hitFlash = 0;
    private int shootTimer;

    public Obstacle(EnemyType type, double startX, double startY, Sprites sprites, double speedMult) {
        this.type = type;
        this.sprites = sprites;
        this.frame = sprites != null ? sprites.randomFrame() : 0;
        this.size = type.size;
        this.speed = BASE_SPEED * type.speed * speedMult;
        this.health = type.health;
        this.x = startX;
        this.y = startY;
        this.shootTimer = 30 + (int) (Math.random() * SHOOT_INTERVAL);

        if (type == EnemyType.ZIGZAG) {
            // Keep the whole weave on screen
            double min = ZIGZAG_AMPLITUDE;
            double max = GamePanel.WIDTH - size - ZIGZAG_AMPLITUDE;
            baseX = Math.max(min, Math.min(max, startX));
            x = baseX;
        }
    }

    // Spawn a new enemy just above the top of the screen
    public static Obstacle spawnAtTop(EnemyType type, double x, Sprites sprites, double speedMult) {
        return new Obstacle(type, x, -type.size, sprites, speedMult);
    }

    public void setDrift(double dx) {
        this.dx = dx;
    }

    @Override
    public void update() {
        age++;
        y += speed;
        if (hitFlash > 0) hitFlash--;
        if (shootTimer > 0) shootTimer--;

        if (type == EnemyType.ZIGZAG) {
            x = baseX + Math.sin(age * ZIGZAG_FREQUENCY) * ZIGZAG_AMPLITUDE;
        } else if (dx != 0) {
            x += dx;
            if (x < 0 || x + size > GamePanel.WIDTH) {
                dx = -dx; // bounce off the walls
                x = Math.max(0, Math.min(GamePanel.WIDTH - size, x));
            }
        }
    }

    // Shooters fire every few seconds while in the top part of the screen
    public boolean readyToShoot() {
        if (type != EnemyType.SHOOTER) return false;
        if (y < 0 || y > GamePanel.HEIGHT * 0.6) return false;
        if (shootTimer > 0) return false;
        shootTimer = SHOOT_INTERVAL;
        return true;
    }

    // Take one hit. Returns true if that destroyed it.
    public boolean hit() {
        health--;
        hitFlash = HIT_FLASH_FRAMES;
        return health <= 0;
    }

    public boolean isOffScreen(int height) {
        return y > height;
    }

    // The face doesn't fill its whole sprite, so the hitbox is a bit smaller
    public Rectangle getBounds() {
        int inset = size / 8;
        return new Rectangle((int) x + inset, (int) y + inset, size - inset * 2, size - inset * 2);
    }

    @Override
    public void draw(Graphics g) {
        BufferedImage img = sprites != null ? sprites.get(type, frame, hitFlash > 0) : null;
        if (img != null) {
            Graphics2D g2d = (Graphics2D) g;
            // Nearest-neighbor keeps the pixel art sharp (Minis are drawn at exactly half size)
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2d.drawImage(img, (int) x, (int) y, size, size, null);
        } else {
            g.setColor(hitFlash > 0 ? Color.WHITE : Color.getHSBColor(Math.max(0, type.hue), 0.8f, 0.9f));
            g.fillOval((int) x, (int) y, size, size);
        }
    }

    public EnemyType getType() { return type; }
    public int getX() { return (int) x; }
    public int getY() { return (int) y; }
    public int centerX() { return (int) x + size / 2; }
    public int centerY() { return (int) y + size / 2; }
}
