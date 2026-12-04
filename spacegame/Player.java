package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Player implements GameObject {
    // Hitbox size (the ship image is drawn centered on this box)
    public static final int WIDTH = 40;
    public static final int HEIGHT = 40;

    public static final int MAX_HEALTH = 5;
    private static final int SPEED = 5;
    private static final int DASH_DISTANCE = 60;
    private static final int DASH_COOLDOWN_FRAMES = 40;   // 0.8 seconds
    private static final int DASH_INVINCIBLE_FRAMES = 15; // 0.3 seconds of dodge
    private static final int HURT_INVINCIBLE_FRAMES = 60; // 1.2 seconds after taking a hit

    private int x, y;
    private int health = 3;
    private int dashCooldown = 0;
    private int dashInvincible = 0;
    private int hurtInvincible = 0;
    private boolean shield = false;
    private Thruster.Style thruster = Thruster.Style.ORANGE;
    private int age = 0; // animation counter for the thruster

    private BufferedImage sprite;

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setSprite(BufferedImage sprite) {
        this.sprite = sprite;
    }

    public void moveLeft() {
        x -= SPEED;
        clamp();
    }

    public void moveRight() {
        x += SPEED;
        clamp();
    }

    public void dashLeft() {
        x -= DASH_DISTANCE;
        startDash();
    }

    public void dashRight() {
        x += DASH_DISTANCE;
        startDash();
    }

    private void startDash() {
        clamp();
        dashCooldown = DASH_COOLDOWN_FRAMES;
        dashInvincible = DASH_INVINCIBLE_FRAMES;
    }

    private void clamp() {
        if (x < 0) x = 0;
        if (x + WIDTH > GamePanel.WIDTH) x = GamePanel.WIDTH - WIDTH;
    }

    public boolean canDash() { return dashCooldown == 0; }

    // 0 = just dashed, 1 = ready again
    public float dashCharge() {
        return 1f - (float) dashCooldown / DASH_COOLDOWN_FRAMES;
    }

    public boolean isDashing() { return dashInvincible > 0; }

    // True when enemies and bullets can't hurt the ship
    public boolean isInvincible() { return isDashing() || hurtInvincible > 0; }

    public void setThruster(Thruster.Style style) { this.thruster = style; }

    public boolean hasShield() { return shield; }
    public void giveShield() { shield = true; }

    public boolean canHeal() { return health < MAX_HEALTH; }
    public void heal() { if (canHeal()) health++; }

    // If the shield is up, it absorbs the hit instead. Returns true if it did.
    public boolean absorbWithShield() {
        if (!shield) return false;
        shield = false;
        hurtInvincible = 30; // short grace period after the shield pops
        return true;
    }

    public void takeDamage() {
        health--;
        hurtInvincible = HURT_INVINCIBLE_FRAMES;
    }
    public int getHealth() { return health; }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int centerX() { return x + WIDTH / 2; }
    public int centerY() { return y + HEIGHT / 2; }

    @Override
    public void update() {
        age++;
        if (dashCooldown > 0) dashCooldown--;
        if (dashInvincible > 0) dashInvincible--;
        if (hurtInvincible > 0) hurtInvincible--;
    }

    @Override
    public void draw(Graphics g) {
        // Blink while recovering from a hit
        boolean visible = hurtInvincible == 0 || (hurtInvincible / 4) % 2 == 0;

        if (!visible) {
            // skip the ship this frame
        } else if (sprite != null) {
            // Center the image on the hitbox so what you see is what gets hit
            int drawX = x + (WIDTH - sprite.getWidth()) / 2;
            int drawY = y + (HEIGHT - sprite.getHeight()) / 2;
            Thruster.draw(g, thruster, drawX, drawY, 1, age);
            g.drawImage(sprite, drawX, drawY, null);
        } else {
            g.setColor(Color.WHITE);
            g.fillRect(x, y, WIDTH, HEIGHT);
        }

        // Shield bubble
        if (shield) {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int r = 36;
            g2d.setColor(new Color(80, 170, 255, 60));
            g2d.fillOval(centerX() - r, centerY() - r, r * 2, r * 2);
            g2d.setColor(new Color(120, 200, 255, 200));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawOval(centerX() - r, centerY() - r, r * 2, r * 2);
            g2d.setStroke(new BasicStroke(1f));
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        }

        // Dash cooldown bar under the ship (only while recharging)
        if (!canDash()) {
            int barW = WIDTH, barH = 4, barX = x, barY = y + HEIGHT + 8;
            g.setColor(new Color(60, 60, 60));
            g.fillRect(barX, barY, barW, barH);
            g.setColor(Color.getHSBColor(dashCharge() * 0.8f, 1f, 1f));
            g.fillRect(barX, barY, (int) (barW * dashCharge()), barH);
        }
    }
}
