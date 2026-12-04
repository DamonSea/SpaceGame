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
    private static final int FRAME_MS = 20;               // ~50 frames per second
    private static final int FIRE_COOLDOWN_FRAMES = 25;   // 25 x 20ms = 0.5 seconds
    private static final double SPAWN_CHANCE = 0.02;      // chance per frame to spawn an enemy

    // Input Manager
    private final InputManager input = new InputManager();

    // Game state
    private enum GameState { MENU, PLAYING, GAME_OVER }
    private GameState gameState = GameState.MENU;

    // Game objects and visuals
    private Player player;
    private Projectile projectile;
    private BufferedImage shipImage;
    private BufferedImage spriteSheet;
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private final List<ParticleExplosion> explosions = new ArrayList<>();
    private final List<AfterImage> afterImages = new ArrayList<>();
    private final Random random = new Random();

    private final HUD hud = new HUD();

    // UI
    private final Timer timer;
    private int score = 0;
    private long startTime, elapsedTime;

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

    private void updateHUD() {
        int health = (player != null) ? player.getHealth() : 0;
        long time = (gameState == GameState.PLAYING)
                ? (System.currentTimeMillis() - startTime)
                : elapsedTime;
        hud.update(score, health, time);
    }

    private void update() {
        switch (gameState) {
            case MENU -> {
                if (input.isEnterPressed()) startGame();
            }
            case PLAYING -> updatePlaying();
            case GAME_OVER -> {
                // Let explosions finish on the Game Over screen, but nothing else moves
                updateExplosions();
                if (input.isRestartPressed()) returnToMenu();
            }
        }
    }

    private void startGame() {
        player = new Player(WIDTH / 2 - Player.WIDTH / 2, HEIGHT - Player.HEIGHT - 20);
        player.setSprite(shipImage);
        projectile = new Projectile();
        obstacles.clear();
        explosions.clear();
        afterImages.clear();
        score = 0;
        elapsedTime = 0;
        fireCooldown = 0;
        dashTrailFramesLeft = 0;
        startTime = System.currentTimeMillis();
        gameState = GameState.PLAYING;
        input.resetOneTimeActions();
        updateHUD();
    }

    private void returnToMenu() {
        player = null;
        projectile = null;
        obstacles.clear();
        explosions.clear();
        afterImages.clear();
        score = 0;
        elapsedTime = 0;
        gameState = GameState.MENU;
        input.resetOneTimeActions();
        updateHUD();
    }

    private void updatePlaying() {
        player.update();
        projectile.update();
        if (fireCooldown > 0) fireCooldown--;

        handleInput();

        // Dash input
        if (input.isDashPressed() && player.canDash()) {
            boolean dashed = false;
            if (input.isLeftPressed()) { player.dashLeft(); dashed = true; }
            else if (input.isRightPressed()) { player.dashRight(WIDTH); dashed = true; }
            if (dashed) dashTrailFramesLeft = 6;
        }

        if (dashTrailFramesLeft > 0) {
            afterImages.add(new AfterImage(player.getX(), player.getY()));
            dashTrailFramesLeft--;
        }
        updateAfterImages();

        // Fire projectile
        if (input.isFirePressed()) {
            fireProjectileIfPossible();
        }

        spawnObstaclesRandomly();
        updateObstacles();
        updateExplosions();
        updateHUD();
    }

    private void handleInput() {
        if (input.isLeftPressed()) player.moveLeft();
        if (input.isRightPressed()) player.moveRight(WIDTH);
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
            if (player.getBounds().intersects(o.getBounds())) {
                explosions.add(new ParticleExplosion(player.getX() + Player.WIDTH / 2, player.getY() + Player.HEIGHT / 2));
                player.takeDamage();
                it.remove();
                if (player.getHealth() <= 0) {
                    elapsedTime = System.currentTimeMillis() - startTime;
                    gameState = GameState.GAME_OVER;
                    input.resetOneTimeActions();
                    return;
                }
                continue;
            }
            if (projectile.isVisible() && projectile.getBounds().intersects(o.getBounds())) {
                explosions.add(new ParticleExplosion(o.getX() + Obstacle.WIDTH / 2, o.getY() + Obstacle.HEIGHT / 2));
                projectile.hide();
                it.remove();
                playPopSound();
                score += 10;
            }
        }
    }

    private void updateExplosions() {
        for (Iterator<ParticleExplosion> it = explosions.iterator(); it.hasNext(); ) {
            ParticleExplosion p = it.next();
            p.update();
            if (!p.isActive()) it.remove();
        }
    }

    private void updateAfterImages() {
        for (Iterator<AfterImage> it = afterImages.iterator(); it.hasNext(); ) {
            AfterImage a = it.next();
            a.alpha -= 0.1f;
            if (a.alpha <= 0) it.remove();
        }
    }

    private void spawnObstaclesRandomly() {
        if (random.nextDouble() < SPAWN_CHANCE) {
            int x = random.nextInt(WIDTH - Obstacle.WIDTH);
            obstacles.add(new Obstacle(x, spriteSheet));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        for (Star s : stars) {
            s.twinkle(HEIGHT);
            g.setColor(s.getColor());
            g.fillOval(s.getX(), s.getY(), 2, 2);
        }

        if (gameState == GameState.MENU) {
            drawMenu(g);
            return;
        }

        drawDashTrail(g);
        if (gameState == GameState.PLAYING) player.draw(g);
        projectile.draw(g);
        for (Obstacle o : obstacles) o.draw(g);
        for (ParticleExplosion pe : explosions) pe.draw(g);

        if (gameState == GameState.GAME_OVER) drawGameOver(g);
    }

    private void drawMenu(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        FontMetrics fm = g.getFontMetrics();

        String title = "STAR FIRE";
        int y = HEIGHT / 2;

        // Draw title
        g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, y - 40);

        // Draw instructions
        String[] lines = {
                "Press RETURN to Start",
                "WASD / Arrows to Move",
                "W / Up to Shoot",
                "S / Down + Direction to Rainbow Dash!"
        };
        for (String line : lines) {
            g.drawString(line, (WIDTH - fm.stringWidth(line)) / 2, y);
            y += 30;
        }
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
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        FontMetrics fm = g.getFontMetrics();
        String msg = "GAME OVER";
        String scoreMsg = "Final Score: " + score;
        String timeMsg = "You survived: " + (elapsedTime / 1000) + " seconds";
        String restart = "Press R to Restart";

        g.drawString(msg, (WIDTH - fm.stringWidth(msg)) / 2, HEIGHT / 2 - 60);
        g.drawString(scoreMsg, (WIDTH - fm.stringWidth(scoreMsg)) / 2, HEIGHT / 2 - 20);
        g.drawString(timeMsg, (WIDTH - fm.stringWidth(timeMsg)) / 2, HEIGHT / 2 + 20);
        g.drawString(restart, (WIDTH - fm.stringWidth(restart)) / 2, HEIGHT / 2 + 60);
    }

    // Uses a frame counter instead of a background thread, so all game
    // state stays on the Swing thread
    private void fireProjectileIfPossible() {
        if (fireCooldown == 0 && !projectile.isVisible()) {
            projectile.fire(player.getX() + Player.WIDTH / 2 - Projectile.WIDTH / 2, player.getY());
            playFireSound();
            fireCooldown = FIRE_COOLDOWN_FRAMES;
        }
    }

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
