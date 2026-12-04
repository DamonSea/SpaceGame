package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

public class Obstacle implements GameObject {

    // Drawn size: matches the 64x64 cells in the sprite sheet, so the
    // pixel art is shown 1:1 with no scaling (keeps it crisp)
    public static final int WIDTH = 64;
    public static final int HEIGHT = 64;

    // The face doesn't fill its whole cell, so the hitbox is a bit smaller
    // than the image to keep collisions fair
    private static final int HITBOX_INSET = 8;

    private static final int SPRITE_SIZE = 64; // Cell size in the sprite sheet
    public static final double BASE_SPEED = 3; // Downward speed on wave 1
    private static final Random RANDOM = new Random();

    private int x;
    private double y;
    private final double speed;
    private BufferedImage obstacleImage;

    // Constructor initializes position and picks a random sprite from the sheet
    public Obstacle(int startX, BufferedImage spriteSheet, double speed) {
        this.x = startX;
        this.speed = speed;
        this.y = -HEIGHT; // Start just above the screen so it slides in

        if (spriteSheet != null) {
            int spritesPerRow = spriteSheet.getWidth() / SPRITE_SIZE;
            int spriteRows = spriteSheet.getHeight() / SPRITE_SIZE;
            int spriteIndex = RANDOM.nextInt(spritesPerRow * spriteRows);
            int sx = (spriteIndex % spritesPerRow) * SPRITE_SIZE;
            int sy = (spriteIndex / spritesPerRow) * SPRITE_SIZE;
            obstacleImage = spriteSheet.getSubimage(sx, sy, SPRITE_SIZE, SPRITE_SIZE);
        }
    }

    // Move the obstacle downward each frame
    public void update() {
        y += speed;
    }

    // Check if the obstacle has gone off screen
    public boolean isOffScreen(int height) {
        return y > height;
    }

    // Return bounding box for collision detection
    public Rectangle getBounds() {
        return new Rectangle(x + HITBOX_INSET, (int) y + HITBOX_INSET,
                WIDTH - HITBOX_INSET * 2, HEIGHT - HITBOX_INSET * 2);
    }

    // Draw the obstacle (image if available, else red rectangle)
    public void draw(Graphics g) {
        if (obstacleImage != null) {
            Graphics2D g2d = (Graphics2D) g;
            // Nearest-neighbor keeps pixel art sharp if it ever gets scaled
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2d.drawImage(obstacleImage, x, (int) y, WIDTH, HEIGHT, null);
        } else {
            g.setColor(Color.RED);
            g.fillRect(x, (int) y, WIDTH, HEIGHT);
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return (int) y;
    }
}
