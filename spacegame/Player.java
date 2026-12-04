package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Player implements GameObject {
    // Hitbox size (the ship image is drawn centered on this box)
    public static final int WIDTH = 40;
    public static final int HEIGHT = 40;

    private static final int SPEED = 5;
    private static final int DASH_DISTANCE = 50;
    private static final int DASH_COOLDOWN_FRAMES = 40; // 40 frames x 20ms = 0.8 seconds

    private int x, y;
    private int health = 3;
    private int dashCooldown = 0;

    private BufferedImage sprite;

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
    }

    // Allow GamePanel to pass in the sprite
    public void setSprite(BufferedImage sprite) {
        this.sprite = sprite;
    }

    public void moveLeft() {
        x -= SPEED;
        clamp(GamePanel.WIDTH);
    }

    public void moveRight(int panelWidth) {
        x += SPEED;
        clamp(panelWidth);
    }

    public void dashLeft() {
        x -= DASH_DISTANCE;
        clamp(GamePanel.WIDTH);
        dashCooldown = DASH_COOLDOWN_FRAMES;
    }

    public void dashRight(int panelWidth) {
        x += DASH_DISTANCE;
        clamp(panelWidth);
        dashCooldown = DASH_COOLDOWN_FRAMES;
    }

    private void clamp(int panelWidth) {
        if (x < 0) x = 0;
        if (x + WIDTH > panelWidth) x = panelWidth - WIDTH;
    }

    public boolean canDash() {
        return dashCooldown == 0;
    }

    public void takeDamage() {
        health--;
    }

    public int getHealth() {
        return health;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public int getX() { return x; }
    public int getY() { return y; }

    @Override
    public void update() {
        if (dashCooldown > 0) dashCooldown--;
    }

    @Override
    public void draw(Graphics g) {
        if (sprite != null) {
            // Center the image on the hitbox so what you see is what gets hit
            int drawX = x + (WIDTH - sprite.getWidth()) / 2;
            int drawY = y + (HEIGHT - sprite.getHeight()) / 2;
            g.drawImage(sprite, drawX, drawY, null);
        } else {
            g.setColor(Color.WHITE);
            g.fillRect(x, y, WIDTH, HEIGHT);
        }
    }
}
