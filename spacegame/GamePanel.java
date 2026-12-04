package spacegame;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel {

    // Game constants
    public static final int WIDTH = 500;
    public static final int HEIGHT = 500;
    private static final int FRAME_MS = 20;              // ~50 frames per second

    // Shooting
    private static final int FIRE_COOLDOWN_FRAMES = 9;   // ~5.5 shots per second

    // Difficulty: a new wave every WAVE_SECONDS, each one faster and busier
    private static final int WAVE_SECONDS = 25;
    private static final double BASE_SPAWN_CHANCE = 0.018;
    private static final double SPAWN_CHANCE_PER_WAVE = 0.005;
    private static final double MAX_SPAWN_CHANCE = 0.055;
    private static final double SPEED_PER_WAVE = 0.10;   // +10% enemy speed each wave
    private static final double MAX_SPEED_MULT = 2.0;
    private static final int WAVE_BANNER_FRAMES = 100;   // 2 seconds

    // Input Manager
    private final InputManager input = new InputManager();

    // Game state
    private enum GameState { MENU, PLAYING, PAUSED, GAME_OVER }
    private GameState gameState = GameState.MENU;

    // Game objects and visuals
    private Player player;
    private BufferedImage shipImage;
    private BufferedImage spriteSheet;
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private final List<ParticleExplosion> explosions = new ArrayList<>();
    private final List<AfterImage> afterImages = new ArrayList<>();
    private final Random random = new Random();

    private final HUD hud = new HUD();

    // Progress
    private final Timer timer;
    private int score = 0;
    private int playFrames = 0;   // frames spent playing (pauses don't count)
    private int wave = 1;
    private int waveBannerFrames = 0;

    // Cooldowns / effects (counted in frames)
    private int fireCooldown = 0;
    private int dashTrailFramesLeft = 0;

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(input);
        setLayout(null);
        add(hud.getLabel());

        shipImage = Assets.loadImage("Images/Asteroid Destroyer.png");
        spriteSheet = Assets.loadImage("Images/AngryGuy.png");

        generateStaticStars(200);
        updateHUD();

        timer = new Timer(FRAME_MS, e -> {
            update();
            repaint();
        });
        timer.start();
    }

    private void generateStaticStars(int count) {
        stars.clear();
        for (int i = 0; i < count; i++) {
            stars.add(new Star(random.nextInt(WIDTH), random.nextInt(HEIGHT)));
        }
    }

    private long elapsedMillis() {
        return (long) playFrames * FRAME_MS;
    }

    private void updateHUD() {
        int health = (player != null) ? player.getHealth() : 0;
        hud.update(score, health, elapsedMillis(), wave);
    }

    // ------------------------------------------------------------------
    // Main loop
    // ------------------------------------------------------------------

    private void update() {
        switch (gameState) {
            case MENU -> {
                if (input.isEnterPressed()) startGame();
            }
            case PLAYING -> {
                if (input.consumePause()) {
                    gameState = GameState.PAUSED;
                    return;
                }
                updatePlaying();
            }
            case PAUSED -> {
                if (input.consumePause()) gameState = GameState.PLAYING;
            }
            case GAME_OVER -> {
                // Let explosions finish on the Game Over screen, but nothing else moves
                updateExplosions();
                if (input.isRestartPressed()) returnToMenu();
            }
        }
    }

    private void startGame() {
        player = new Player(WIDTH / 2 - Player.WIDTH / 2, HEIGHT - Player.HEIGHT - 24);
        player.setSprite(shipImage);
        clearWorld();
        score = 0;
        playFrames = 0;
        wave = 1;
        waveBannerFrames = WAVE_BANNER_FRAMES;
        fireCooldown = 0;
        dashTrailFramesLeft = 0;
        gameState = GameState.PLAYING;
        input.resetOneTimeActions();
        updateHUD();
    }

    private void returnToMenu() {
        player = null;
        clearWorld();
        score = 0;
        playFrames = 0;
        wave = 1;
        gameState = GameState.MENU;
        input.resetOneTimeActions();
        updateHUD();
    }

    private void clearWorld() {
        obstacles.clear();
        projectiles.clear();
        explosions.clear();
        afterImages.clear();
    }

    private void updatePlaying() {
        playFrames++;
        updateWave();

        player.update();
        if (fireCooldown > 0) fireCooldown--;

        handleMovement();
        handleDash();
        if (input.isFirePressed()) fireIfPossible();

        updateAfterImages();
        spawnObstaclesRandomly();
        updateProjectiles();
        updateObstacles();
        updateExplosions();
        updateHUD();
    }

    // ------------------------------------------------------------------
    // Difficulty
    // ------------------------------------------------------------------

    private void updateWave() {
        int newWave = 1 + (int) (elapsedMillis() / 1000 / WAVE_SECONDS);
        if (newWave != wave) {
            wave = newWave;
            waveBannerFrames = WAVE_BANNER_FRAMES;
        }
        if (waveBannerFrames > 0) waveBannerFrames--;
    }

    private double spawnChance() {
        return Math.min(MAX_SPAWN_CHANCE, BASE_SPAWN_CHANCE + SPAWN_CHANCE_PER_WAVE * (wave - 1));
    }

    private double speedMultiplier() {
        return Math.min(MAX_SPEED_MULT, 1.0 + SPEED_PER_WAVE * (wave - 1));
    }

    // ------------------------------------------------------------------
    // Player actions
    // ------------------------------------------------------------------

    private void handleMovement() {
        if (input.isLeftPressed()) player.moveLeft();
        if (input.isRightPressed()) player.moveRight();
    }

    private void handleDash() {
        if (!input.isDashPressed() || !player.canDash()) return;
        boolean dashed = false;
        if (input.isLeftPressed()) { player.dashLeft(); dashed = true; }
        else if (input.isRightPressed()) { player.dashRight(); dashed = true; }
        if (dashed) dashTrailFramesLeft = 6;
    }

    private void fireIfPossible() {
        if (fireCooldown > 0) return;
        projectiles.add(Projectile.playerShot(player.centerX(), player.getY(), 0));
        playFireSound();
        fireCooldown = FIRE_COOLDOWN_FRAMES;
    }

    // ------------------------------------------------------------------
    // World updates
    // ------------------------------------------------------------------

    private void updateAfterImages() {
        if (dashTrailFramesLeft > 0) {
            afterImages.add(new AfterImage(player.getX(), player.getY()));
            dashTrailFramesLeft--;
        }
        for (Iterator<AfterImage> it = afterImages.iterator(); it.hasNext(); ) {
            AfterImage a = it.next();
            a.alpha -= 0.1f;
            if (a.alpha <= 0) it.remove();
        }
    }

    private void spawnObstaclesRandomly() {
        if (random.nextDouble() < spawnChance()) {
            int x = random.nextInt(WIDTH - Obstacle.WIDTH);
            obstacles.add(new Obstacle(x, spriteSheet, Obstacle.BASE_SPEED * speedMultiplier()));
        }
    }

    private void updateProjectiles() {
        for (Iterator<Projectile> it = projectiles.iterator(); it.hasNext(); ) {
            Projectile p = it.next();
            p.update();
            if (!p.isActive()) it.remove();
        }
    }

    private void updateObstacles() {
        Iterator<Obstacle> it = obstacles.iterator();
        while (it.hasNext()) {
            Obstacle o = it.next();
            o.update();
            if (o.isOffScreen(HEIGHT)) {
                it.remove();
                continue;
            }

            // Hit by a player bullet?
            boolean destroyed = false;
            for (Projectile p : projectiles) {
                if (p.isActive() && p.isFromPlayer() && p.getBounds().intersects(o.getBounds())) {
                    p.hide();
                    destroyed = true;
                    break;
                }
            }
            if (destroyed) {
                explosions.add(new ParticleExplosion(o.getX() + Obstacle.WIDTH / 2, o.getY() + Obstacle.HEIGHT / 2));
                it.remove();
                playPopSound();
                score += 10;
                continue;
            }

            // Ran into the player? (dashing through enemies is safe)
            if (!player.isInvincible() && player.getBounds().intersects(o.getBounds())) {
                it.remove();
                hurtPlayer();
                if (gameState != GameState.PLAYING) return;
            }
        }
    }

    private void hurtPlayer() {
        explosions.add(new ParticleExplosion(player.centerX(), player.centerY()));
        player.takeDamage();
        if (player.getHealth() <= 0) {
            gameState = GameState.GAME_OVER;
            input.resetOneTimeActions();
        }
    }

    private void updateExplosions() {
        for (Iterator<ParticleExplosion> it = explosions.iterator(); it.hasNext(); ) {
            ParticleExplosion p = it.next();
            p.update();
            if (!p.isActive()) it.remove();
        }
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        boolean frozen = gameState == GameState.PAUSED;
        for (Star s : stars) {
            if (!frozen) s.twinkle(HEIGHT);
            g.setColor(s.getColor());
            g.fillOval(s.getX(), s.getY(), 2, 2);
        }

        if (gameState == GameState.MENU) {
            drawMenu(g);
            return;
        }

        drawDashTrail(g);
        if (gameState != GameState.GAME_OVER) player.draw(g);
        for (Projectile p : projectiles) p.draw(g);
        for (Obstacle o : obstacles) o.draw(g);
        for (ParticleExplosion pe : explosions) pe.draw(g);

        if (waveBannerFrames > 0 && gameState == GameState.PLAYING) drawWaveBanner(g);
        if (gameState == GameState.PAUSED) drawCentered(g, new String[]{"PAUSED", "Press P to resume"}, HEIGHT / 2 - 20);
        if (gameState == GameState.GAME_OVER) drawGameOver(g);
    }

    private void drawCentered(Graphics g, String[] lines, int startY) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        FontMetrics fm = g.getFontMetrics();
        int y = startY;
        for (String line : lines) {
            g.drawString(line, (WIDTH - fm.stringWidth(line)) / 2, y);
            y += 40;
        }
    }

    private void drawMenu(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 36));
        FontMetrics fm = g.getFontMetrics();
        String title = "STAR FIRE";
        g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, 150);

        g.setFont(new Font("Arial", Font.BOLD, 20));
        fm = g.getFontMetrics();
        String start = "Press RETURN to Start";
        g.drawString(start, (WIDTH - fm.stringWidth(start)) / 2, 210);

        g.setFont(new Font("Arial", Font.PLAIN, 16));
        fm = g.getFontMetrics();
        String[] lines = {
                "A / D or Arrows to Move",
                "Space, W or Up to Shoot (hold to auto-fire)",
                "S / Down + Direction to Rainbow Dash",
                "You're invincible while dashing!",
                "P to Pause"
        };
        int y = 270;
        for (String line : lines) {
            g.drawString(line, (WIDTH - fm.stringWidth(line)) / 2, y);
            y += 26;
        }
    }

    private void drawWaveBanner(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        Composite original = g2d.getComposite();
        float alpha = Math.min(1f, waveBannerFrames / 30f);
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2d.setColor(Color.YELLOW);
        g2d.setFont(new Font("Arial", Font.BOLD, 32));
        String text = "WAVE " + wave;
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, HEIGHT / 2 - 60);
        g2d.setComposite(original);
    }

    private void drawDashTrail(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        Composite original = g2d.getComposite();
        for (AfterImage a : afterImages) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, a.alpha)));
            float hue = (1.0f - a.alpha) * 0.8f;
            g2d.setColor(Color.getHSBColor(hue, 1.0f, 1.0f));
            g2d.fillRect(a.x, a.y, Player.WIDTH, Player.HEIGHT);
        }
        g2d.setComposite(original);
    }

    private void drawGameOver(Graphics g) {
        drawCentered(g, new String[]{
                "GAME OVER",
                "Final Score: " + score,
                "You survived: " + (elapsedMillis() / 1000) + " seconds",
                "Reached wave " + wave,
                "Press R to Restart"
        }, HEIGHT / 2 - 80);
    }

    // ------------------------------------------------------------------
    // Sound
    // ------------------------------------------------------------------

    private void playFireSound() {
        SoundPlayer.play("Sounds/pewpew.wav");
    }

    private void playPopSound() {
        SoundPlayer.play("Sounds/poppy.wav");
    }

    // Inner class to manage dash afterimages
    private static class AfterImage {
        int x, y;
        float alpha;
        AfterImage(int x, int y) {
            this.x = x;
            this.y = y;
            this.alpha = 1.0f;
        }
    }
}
