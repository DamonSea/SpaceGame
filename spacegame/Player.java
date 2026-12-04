package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Player implements GameObject {
    // Hitbox size (the ship image is drawn centered on this box)
    public static final int WIDTH = 40;
    public static final int HEIGHT = 40;

    public static final int MAX_HEALTH = 5;
    private static final int SPEED = 5;
    private static final int DASH_DISTANCE = 120;
    private static final int DASH_FRAMES = 9;             // the swoosh itself takes ~0.18 seconds
    private static final int DASH_COOLDOWN_FRAMES = 75;   // 1.5 seconds between dashes
    private static final int DASH_INVINCIBLE_FRAMES = DASH_FRAMES + 8; // safe during and just after
    private static final int READY_FLASH_FRAMES = 10;
    private static final int HURT_INVINCIBLE_FRAMES = 60; // 1.2 seconds after taking a hit

    private int x, y;
    private int health = 3;
    private int dashCooldown = 0;
    private int dashInvincible = 0;
    private int dashFramesLeft = 0;      // > 0 while the ship is swooshing sideways
    private int dashStartX, dashTargetX;
    private int lastDirection = 1;       // -1 left, 1 right: used if you dash without holding a direction
    private int readyFlash = 0;          // ship glows briefly when the dash recharges
    private int hurtInvincible = 0;
    private boolean shield = false;
    private Thruster.Style thruster = Thruster.Style.ORANGE;
    private int age = 0; // animation counter for the thruster

    private BufferedImage sprite;
    private BufferedImage whiteSprite;   // for the "dash ready" glow

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setSprite(BufferedImage sprite) {
        this.sprite = sprite;
        this.whiteSprite = sprite == null ? null : tint(sprite, Color.WHITE);
    }

    // Same shape as the image, filled with one color (keeps transparency)
    public static BufferedImage tint(BufferedImage src, Color color) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int rgb = color.getRGB() & 0xFFFFFF;
        for (int yy = 0; yy < src.getHeight(); yy++) {
            for (int xx = 0; xx < src.getWidth(); xx++) {
                int a = (src.getRGB(xx, yy) >>> 24) & 0xFF;
                if (a != 0) out.setRGB(xx, yy, (a << 24) | rgb);
            }
        }
        return out;
    }

    public void moveLeft() {
        x -= SPEED;
        lastDirection = -1;
        clamp();
    }

    public void moveRight() {
        x += SPEED;
        lastDirection = 1;
        clamp();
    }

    /**
     * Start a dash. direction: -1 left, 1 right, 0 = the way you last moved.
     * Returns false if it can't dash (recharging, or already against that wall).
     */
    public boolean startDash(int direction) {
        if (!canDash()) return false;
        if (direction == 0) direction = lastDirection;
        int target = Math.max(0, Math.min(GamePanel.WIDTH - WIDTH, x + direction * DASH_DISTANCE));
        if (Math.abs(target - x) < 10) return false; // nowhere to go
        lastDirection = direction;
        dashStartX = x;
        dashTargetX = target;
        dashFramesLeft = DASH_FRAMES;
        dashCooldown = DASH_COOLDOWN_FRAMES;
        dashInvincible = DASH_INVINCIBLE_FRAMES;
        return true;
    }

    // True during the swoosh itself (the ship rams anything it passes through)
    public boolean isDashMoving() { return dashFramesLeft > 0; }

    // Where the ship image is drawn (it's bigger than the hitbox and centered on it)
    public int spriteX() { return sprite == null ? x : x + (WIDTH - sprite.getWidth()) / 2; }
    public int spriteY() { return sprite == null ? y : y + (HEIGHT - sprite.getHeight()) / 2; }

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
        if (dashFramesLeft > 0) {
            // Ease out: fast at the start, settling into place at the end
            dashFramesLeft--;
            float t = 1f - dashFramesLeft / (float) DASH_FRAMES;
            float eased = 1f - (1f - t) * (1f - t) * (1f - t);
            x = Math.round(dashStartX + (dashTargetX - dashStartX) * eased);
        }
        if (dashCooldown > 0) {
            dashCooldown--;
            if (dashCooldown == 0) readyFlash = READY_FLASH_FRAMES;
        }
        if (readyFlash > 0) readyFlash--;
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
            // Quick white glow when the dash is ready again
            if (readyFlash > 0 && whiteSprite != null) {
                Graphics2D g2d = (Graphics2D) g;
                Composite original = g2d.getComposite();
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f * readyFlash / READY_FLASH_FRAMES));
                g2d.drawImage(whiteSprite, drawX, drawY, null);
                g2d.setComposite(original);
            }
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
