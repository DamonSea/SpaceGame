package spacegame;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.KeyEvent;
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

    // Hit feedback
    private static final int SHAKE_FRAMES = 14;
    private static final int SHAKE_STRENGTH = 7;
    private static final int DAMAGE_FLASH_FRAMES = 8;
    private static final double ENEMY_BULLET_SPEED = 4;

    // Power-ups
    private static final double DROP_CHANCE = 0.10;      // chance a killed enemy drops one
    private static final double TANK_DROP_CHANCE = 0.35; // tanks are worth the effort
    // Rapid Fire stacks too: frames between shots at stack 1, 2 and 3 (~12, ~17, 25 shots per second)
    private static final int[] RAPID_FIRE_COOLDOWNS = {4, 3, 2};
    private static final int MAX_RAPID_LEVEL = RAPID_FIRE_COOLDOWNS.length;
    private static final int FIRE_SOUND_GAP = 4;         // don't play "pew" more than ~12 times a second
    private static final double SPREAD_ANGLE = 2.5;      // sideways speed added per step out from the center
    private static final int MAX_SPREAD_LEVEL = 4;       // stacks up to 4: 3, 5, 7, then 9 shots

    // Input Manager
    private final InputManager input = new InputManager();

    // Game state
    private enum GameState { MENU, PLAYING, PAUSED, GAME_OVER, OPTIONS }
    private GameState gameState = GameState.MENU;

    // Game objects and visuals
    private Player player;
    private BufferedImage shipImage;
    private Sprites sprites;
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private final List<ParticleExplosion> explosions = new ArrayList<>();
    private final List<AfterImage> afterImages = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final Random random = new Random();

    private final Map<GameMode, HighScore> highScores = new EnumMap<>(GameMode.class);
    // Soundtrack: Hyperdrive, then Neon Swarm, then back again (made by tools/compose_music.py)
    private final MusicPlayer music = new MusicPlayer("Sounds/music-hyperdrive.wav", "Sounds/music-neon-swarm.wav");
    private final Settings settings = new Settings();
    private final CrtFilter crtFilter = new CrtFilter(WIDTH, HEIGHT);

    // Options screen
    private static final String[] OPTION_LABELS =
            {"CRT FILTER", "RAINBOW STARS", "THRUSTER", "SHOTS", "SHOT COLOR", "SCREEN SHAKE", "BACK"};

    // Pause menu
    private static final String[] PAUSE_ITEMS = {"RESUME", "OPTIONS", "QUIT TO MENU"};
    private int pauseIndex = 0;
    private int optionIndex = 0;
    private GameState optionsReturnState = GameState.MENU; // menu or pause, whichever opened it

    // Progress
    private final Timer timer;
    private int score = 0;
    private int playFrames = 0;   // frames spent playing (pauses don't count)
    private int wave = 1;
    private int waveBannerFrames = 0;
    private EnemyType waveBannerEnemy = null;   // new enemy announced with the wave
    private int uiFrames = 0;                    // drives blinking and bobbing on menus

    // Cooldowns / effects (counted in frames)
    private int fireCooldown = 0;
    private boolean dashKeyWasDown = false;           // dash fires on a fresh press, not by holding
    private final Set<Obstacle> dashHits = new HashSet<>(); // each enemy is rammed once per dash
    private final BufferedImage[] shipTints = new BufferedImage[12]; // rainbow copies of the ship for the trail
    private int trailHue = 0;
    private int shakeFrames = 0;
    private int damageFlashFrames = 0;
    private int rapidFireFrames = 0;
    private int rapidLevel = 0;       // grabbing Rapid Fire again while it's active stacks it
    private int fireSoundCooldown = 0;
    private int multiplierPulse = 0;  // the HUD multiplier pops when it goes up
    private int spreadShotFrames = 0;
    private int spreadLevel = 0;      // grabbing Spread Shot again while it's active stacks it
    private boolean newHighScore = false;
    private int leakFlashFrames = 0;   // Defense: bottom line lights up when an enemy gets through

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(input);

        shipImage = Assets.loadImage("Images/Asteroid Destroyer.png");
        sprites = new Sprites(Assets.loadImage("Images/AngryGuy.png"));
        if (shipImage != null) {
            for (int i = 0; i < shipTints.length; i++) {
                shipTints[i] = Player.tint(shipImage, Color.getHSBColor(i / (float) shipTints.length, 0.8f, 1f));
            }
        }
        for (GameMode m : GameMode.values()) highScores.put(m, new HighScore(m.highScoreFile));

        generateStaticStars(200);

        timer = new Timer(FRAME_MS, e -> {
            update();
            repaint();
        });
        timer.start();
        music.play();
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


    // ------------------------------------------------------------------
    // Main loop
    // ------------------------------------------------------------------

    private void update() {
        uiFrames++;
        if (input.consumeMute()) music.toggleMute();

        switch (gameState) {
            case MENU -> updateMenu();
            case PLAYING -> {
                if (input.consumePause()) {
                    gameState = GameState.PAUSED;
                    pauseIndex = 0;
                    input.resetOneTimeActions(); // forget keys pressed during play
                    return;
                }
                updatePlaying();
            }
            case PAUSED -> updatePauseMenu();
            case OPTIONS -> updateOptions();
            case GAME_OVER -> {
                // Let explosions and effects finish on the Game Over screen, but nothing else moves
                updateExplosions();
                updateEffects();
                if (input.isRestartPressed()) returnToMenu();
            }
        }
    }

    private GameMode mode() {
        return settings.mode;
    }

    private HighScore highScore() {
        return highScores.get(mode());
    }

    // Main menu: Left / Right picks the mode, O opens options, Enter starts
    private void updateMenu() {
        Integer k;
        while ((k = input.pollTap()) != null) {
            switch (k) {
                case KeyEvent.VK_LEFT, KeyEvent.VK_A -> { settings.mode = mode().next(-1); settings.save(); }
                case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> { settings.mode = mode().next(1); settings.save(); }
                case KeyEvent.VK_O -> { openOptions(); return; }
                case KeyEvent.VK_ENTER -> { startGame(); return; }
                default -> { }
            }
        }
        // (Enter was handled as a fresh press above, so holding it after quitting doesn't restart)
    }

    // Pause menu: Up / Down to choose, Enter to pick, P or Esc to resume
    private void updatePauseMenu() {
        Integer k;
        while ((k = input.pollTap()) != null) {
            switch (k) {
                case KeyEvent.VK_UP, KeyEvent.VK_W -> pauseIndex = (pauseIndex + PAUSE_ITEMS.length - 1) % PAUSE_ITEMS.length;
                case KeyEvent.VK_DOWN, KeyEvent.VK_S -> pauseIndex = (pauseIndex + 1) % PAUSE_ITEMS.length;
                case KeyEvent.VK_P, KeyEvent.VK_ESCAPE -> { resume(); return; }
                case KeyEvent.VK_O -> { openOptions(); return; }
                case KeyEvent.VK_ENTER -> {
                    switch (pauseIndex) {
                        case 0 -> resume();
                        case 1 -> openOptions();
                        default -> quitToMenu();
                    }
                    return;
                }
                default -> { }
            }
        }
    }

    private void resume() {
        gameState = GameState.PLAYING;
        input.resetOneTimeActions();
    }

    // Leaving mid-game still counts your score toward the high score
    private void quitToMenu() {
        highScore().submit(score);
        returnToMenu();
    }

    // Reads all key presses since last frame; true if any of them was this key
    private boolean tappedKey(int keyCode) {
        boolean found = false;
        Integer k;
        while ((k = input.pollTap()) != null) {
            if (k == keyCode) found = true;
        }
        return found;
    }

    // ------------------------------------------------------------------
    // Options screen
    // ------------------------------------------------------------------

    private void openOptions() {
        optionsReturnState = gameState;
        optionIndex = 0;
        gameState = GameState.OPTIONS;
        input.resetOneTimeActions();
    }

    private void closeOptions() {
        settings.save();
        gameState = optionsReturnState;
        input.resetOneTimeActions();
    }

    private void updateOptions() {
        int count = OPTION_LABELS.length;
        Integer k;
        while ((k = input.pollTap()) != null) {
            switch (k) {
                case KeyEvent.VK_UP, KeyEvent.VK_W -> optionIndex = (optionIndex + count - 1) % count;
                case KeyEvent.VK_DOWN, KeyEvent.VK_S -> optionIndex = (optionIndex + 1) % count;
                case KeyEvent.VK_LEFT, KeyEvent.VK_A -> changeOption(-1);
                case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                    if (optionIndex == count - 1) { closeOptions(); return; }
                    changeOption(1);
                }
                case KeyEvent.VK_ESCAPE, KeyEvent.VK_O, KeyEvent.VK_BACK_SPACE -> { closeOptions(); return; }
                default -> { }
            }
        }
    }

    private void changeOption(int dir) {
        switch (optionIndex) {
            case 0 -> settings.crtFilter = !settings.crtFilter;
            case 1 -> settings.rainbowStars = !settings.rainbowStars;
            case 2 -> {
                Thruster.Style[] styles = Thruster.Style.values();
                int i = (settings.thruster.ordinal() + dir + styles.length) % styles.length;
                settings.thruster = styles[i];
            }
            case 3 -> settings.shotStyle = settings.shotStyle == Projectile.Style.PIXEL
                    ? Projectile.Style.CLASSIC : Projectile.Style.PIXEL;
            case 4 -> {
                Projectile.ShotColor[] colors = Projectile.ShotColor.values();
                settings.shotColor = colors[(settings.shotColor.ordinal() + dir + colors.length) % colors.length];
            }
            case 5 -> settings.screenShake = !settings.screenShake;
            default -> { }
        }
        settings.save();
    }

    private void startGame() {
        player = new Player(WIDTH / 2 - Player.WIDTH / 2, HEIGHT - Player.HEIGHT - 24);
        player.setSprite(shipImage);
        clearWorld();
        score = 0;
        playFrames = 0;
        wave = 1;
        waveBannerFrames = WAVE_BANNER_FRAMES;
        waveBannerEnemy = null;
        fireCooldown = 0;
        dashKeyWasDown = false;
        dashHits.clear();
        shakeFrames = 0;
        damageFlashFrames = 0;
        rapidFireFrames = 0;
        rapidLevel = 0;
        multiplierPulse = 0;
        spreadShotFrames = 0;
        spreadLevel = 0;
        newHighScore = false;
        leakFlashFrames = 0;
        gameState = GameState.PLAYING;
        input.resetOneTimeActions();
    }

    private void returnToMenu() {
        player = null;
        clearWorld();
        score = 0;
        playFrames = 0;
        wave = 1;
        gameState = GameState.MENU;
        input.resetOneTimeActions();
    }

    private void clearWorld() {
        obstacles.clear();
        projectiles.clear();
        explosions.clear();
        afterImages.clear();
        floatingTexts.clear();
        powerUps.clear();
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
        updatePowerUps();
        updateExplosions();
        updateEffects();
    }

    // ------------------------------------------------------------------
    // Difficulty
    // ------------------------------------------------------------------

    private void updateWave() {
        int newWave = 1 + (int) (elapsedMillis() / 1000 / WAVE_SECONDS);
        if (newWave != wave) {
            wave = newWave;
            waveBannerFrames = WAVE_BANNER_FRAMES;
            waveBannerEnemy = null;
            for (EnemyType t : EnemyType.values()) {
                if (t.unlockWave == wave) waveBannerEnemy = t;
            }
        }
        if (waveBannerFrames > 0) waveBannerFrames--;
    }

    private double spawnChance() {
        double chance = Math.min(MAX_SPAWN_CHANCE, BASE_SPAWN_CHANCE + SPAWN_CHANCE_PER_WAVE * (wave - 1));
        return chance * mode().spawnScale;
    }

    // Pick a random enemy type from the ones unlocked so far, using their weights
    private EnemyType pickEnemyType() {
        int total = 0;
        for (EnemyType t : EnemyType.values()) {
            if (t.unlockWave <= wave) total += t.weight;
        }
        int roll = random.nextInt(total);
        for (EnemyType t : EnemyType.values()) {
            if (t.unlockWave > wave) continue;
            roll -= t.weight;
            if (roll < 0) return t;
        }
        return EnemyType.BASIC;
    }

    private double speedMultiplier() {
        return Math.min(MAX_SPEED_MULT, 1.0 + SPEED_PER_WAVE * (wave - 1));
    }

    // ------------------------------------------------------------------
    // Player actions
    // ------------------------------------------------------------------

    private void handleMovement() {
        if (player.isDashMoving()) return; // the dash carries the ship on its own
        if (input.isLeftPressed()) player.moveLeft();
        if (input.isRightPressed()) player.moveRight();
    }

    // S / Down + a direction dashes that way. With no direction held, it dashes
    // the way you were last moving.
    private void handleDash() {
        boolean down = input.isDashPressed();
        boolean fresh = down && !dashKeyWasDown;
        dashKeyWasDown = down;
        if (!fresh) return;

        int dir = input.isLeftPressed() ? -1 : input.isRightPressed() ? 1 : 0;
        if (player.startDash(dir)) {
            dashHits.clear();
            SoundPlayer.play("Sounds/dash.wav");
        }
    }

    private void fireIfPossible() {
        if (fireCooldown > 0) return;
        projectiles.add(Projectile.playerShot(player.centerX(), player.getY(), 0, settings.shotStyle, settings.shotColor));
        // Spread Shot fans out extra shots on each side, one more pair per stack
        for (int i = 1; i <= spreadLevel; i++) {
            for (int side = -1; side <= 1; side += 2) {
                projectiles.add(Projectile.playerShot(player.centerX() + side * 8 * i, player.getY() + 6 * i,
                        side * SPREAD_ANGLE * i, settings.shotStyle, settings.shotColor));
            }
        }
        if (fireSoundCooldown == 0) {
            playFireSound();
            fireSoundCooldown = FIRE_SOUND_GAP;
        }
        fireCooldown = rapidLevel > 0 ? RAPID_FIRE_COOLDOWNS[rapidLevel - 1] : FIRE_COOLDOWN_FRAMES;
    }

    // Score multiplier: one step for every power-up stack you have going
    // (Spread x2 + Rapid x1 = x3). Back to x1 when the timers run out.
    private int scoreMultiplier() {
        return Math.max(1, spreadLevel + rapidLevel);
    }

    // ------------------------------------------------------------------
    // Power-ups
    // ------------------------------------------------------------------

    private void maybeDropPowerUp(Obstacle o) {
        double chance = o.getType() == EnemyType.TANK ? TANK_DROP_CHANCE : DROP_CHANCE;
        if (random.nextDouble() >= chance) return;

        int total = 0;
        for (PowerUpType t : PowerUpType.values()) total += t.weight;
        int roll = random.nextInt(total);
        PowerUpType pick = PowerUpType.RAPID;
        for (PowerUpType t : PowerUpType.values()) {
            roll -= t.weight;
            if (roll < 0) { pick = t; break; }
        }
        // No point dropping a heart at full health, or a shield you already have
        if (pick == PowerUpType.HEART && !player.canHeal()) pick = PowerUpType.RAPID;
        if (pick == PowerUpType.SHIELD && player.hasShield()) pick = PowerUpType.SPREAD;

        powerUps.add(new PowerUp(pick, o.centerX(), o.centerY()));
    }

    private void updatePowerUps() {
        if (fireSoundCooldown > 0) fireSoundCooldown--;
        if (multiplierPulse > 0) multiplierPulse--;
        if (rapidFireFrames > 0) {
            rapidFireFrames--;
            if (rapidFireFrames == 0) rapidLevel = 0; // ran out: back to normal fire rate
        }
        if (spreadShotFrames > 0) {
            spreadShotFrames--;
            if (spreadShotFrames == 0) spreadLevel = 0; // ran out: back to a single shot
        }

        for (Iterator<PowerUp> it = powerUps.iterator(); it.hasNext(); ) {
            PowerUp p = it.next();
            p.update();
            if (p.isOffScreen()) {
                it.remove();
            } else if (p.getBounds().intersects(player.getBounds())) {
                it.remove();
                collect(p.getType());
            }
        }
    }

    private void collect(PowerUpType type) {
        switch (type) {
            case RAPID -> {
                rapidLevel = Math.min(MAX_RAPID_LEVEL, rapidLevel + 1);
                rapidFireFrames = type.duration; // stacking also refreshes the timer
            }
            case SPREAD -> {
                spreadLevel = Math.min(MAX_SPREAD_LEVEL, spreadLevel + 1);
                spreadShotFrames = type.duration; // stacking also refreshes the timer
            }
            case SHIELD -> player.giveShield();
            case HEART -> player.heal();
        }
        String label = type.displayName + "!";
        if (type == PowerUpType.SPREAD && spreadLevel > 1) label = "Spread x" + spreadLevel + "!";
        if (type == PowerUpType.RAPID && rapidLevel > 1) label = "Rapid x" + rapidLevel + "!";
        if (type == PowerUpType.SPREAD || type == PowerUpType.RAPID) multiplierPulse = 20;
        floatingTexts.add(new FloatingText(label, player.centerX(), player.getY() - 10, type.color));
        SoundPlayer.play("Sounds/powerup.wav");
    }

    // ------------------------------------------------------------------
    // World updates
    // ------------------------------------------------------------------

    private void updateAfterImages() {
        if (player.isDashMoving()) {
            // leave a rainbow copy of the ship behind every frame of the swoosh
            trailHue = (trailHue + 1) % shipTints.length;
            afterImages.add(new AfterImage(player.spriteX(), player.spriteY(), trailHue));
        }
        for (Iterator<AfterImage> it = afterImages.iterator(); it.hasNext(); ) {
            AfterImage a = it.next();
            a.alpha -= 0.08f;
            if (a.alpha <= 0) it.remove();
        }
    }

    private void spawnObstaclesRandomly() {
        if (random.nextDouble() < spawnChance()) {
            EnemyType type = pickEnemyType();
            int x = random.nextInt(WIDTH - type.size);
            obstacles.add(Obstacle.spawnAtTop(type, x, sprites, speedMultiplier()));
        }
    }

    private void updateProjectiles() {
        for (Iterator<Projectile> it = projectiles.iterator(); it.hasNext(); ) {
            Projectile p = it.next();
            p.update();
            // Dashing through enemy bullets wipes them out
            if (!p.isFromPlayer() && p.isActive() && player.isDashMoving()
                    && player.getBounds().intersects(p.getBounds())) {
                p.hide();
                Rectangle b = p.getBounds();
                explosions.add(new ParticleExplosion(b.x + b.width / 2, b.y + b.height / 2, 6, new Color(255, 140, 0)));
            }
            if (!p.isFromPlayer() && p.isActive() && !player.isInvincible()
                    && player.getBounds().intersects(p.getBounds())) {
                p.hide();
                hurtPlayer();
                if (gameState != GameState.PLAYING) return;
            }
            if (!p.isActive()) it.remove();
        }
    }

    private void updateObstacles() {
        List<Obstacle> spawned = new ArrayList<>();
        Iterator<Obstacle> it = obstacles.iterator();
        while (it.hasNext()) {
            Obstacle o = it.next();
            o.update();
            if (o.isOffScreen(HEIGHT)) {
                it.remove();
                if (mode() == GameMode.DEFENSE) {
                    enemyGotThrough(o);
                    if (gameState != GameState.PLAYING) return;
                }
                continue;
            }

            if (o.readyToShoot()) shootAtPlayer(o);

            // Hit by a player bullet?
            boolean destroyed = false;
            for (Projectile p : projectiles) {
                if (p.isActive() && p.isFromPlayer() && p.getBounds().intersects(o.getBounds())) {
                    p.hide();
                    if (o.hit()) {
                        destroyed = true;
                        break;
                    }
                    // Tough enemy took a hit but is still alive
                    explosions.add(new ParticleExplosion(o.centerX(), o.centerY(), 6, o.getType().color()));
                }
            }

            // Rammed by a dash? Each enemy can only be rammed once per dash.
            if (!destroyed && player.isDashMoving() && !dashHits.contains(o)
                    && player.getBounds().intersects(o.getBounds())) {
                dashHits.add(o);
                shakeFrames = Math.max(shakeFrames, 4);
                if (o.hit()) destroyed = true;
                else explosions.add(new ParticleExplosion(o.centerX(), o.centerY(), 8, o.getType().color()));
            }
            if (destroyed) {
                it.remove();
                killEnemy(o, spawned);
                continue;
            }

            // Ran into the player? (dashing or blinking after a hit is safe)
            if (!player.isInvincible() && player.getBounds().intersects(o.getBounds())) {
                it.remove();
                explosions.add(new ParticleExplosion(o.centerX(), o.centerY(), 20, o.getType().color()));
                hurtPlayer();
                if (gameState != GameState.PLAYING) return;
            }
        }
        obstacles.addAll(spawned);
    }

    private void killEnemy(Obstacle o, List<Obstacle> spawned) {
        EnemyType type = o.getType();
        explosions.add(new ParticleExplosion(o.centerX(), o.centerY(), type.size >= 64 ? 24 : 12, type.color()));
        playPopSound();
        int points = type.points * scoreMultiplier();
        score += points;
        floatingTexts.add(new FloatingText("+" + points, o.centerX(), o.getY(),
                scoreMultiplier() > 1 ? new Color(255, 170, 40) : Color.YELLOW));
        maybeDropPowerUp(o);

        // Splitters break into two Minis that drift apart
        if (type == EnemyType.SPLITTER) {
            int half = EnemyType.MINI.size;
            for (int dir = -1; dir <= 1; dir += 2) {
                Obstacle mini = new Obstacle(EnemyType.MINI, o.centerX() - half / 2.0 + dir * half / 2.0,
                        o.centerY() - half / 2.0, sprites, speedMultiplier());
                mini.setDrift(dir * 1.5);
                spawned.add(mini);
            }
        }
    }

    // Shooters fire an orange bullet aimed at where the player is now
    private void shootAtPlayer(Obstacle o) {
        double sx = o.centerX(), sy = o.getY() + EnemyType.SHOOTER.size - 8;
        double ddx = player.centerX() - sx, ddy = player.centerY() - sy;
        double len = Math.max(1, Math.hypot(ddx, ddy));
        projectiles.add(new Projectile(sx - 4, sy, ddx / len * ENEMY_BULLET_SPEED, ddy / len * ENEMY_BULLET_SPEED,
                8, 8, new Color(255, 140, 0), false));
    }

    private void updateEffects() {
        if (shakeFrames > 0) shakeFrames--;
        if (damageFlashFrames > 0) damageFlashFrames--;
        if (leakFlashFrames > 0) leakFlashFrames--;
        for (Iterator<FloatingText> it = floatingTexts.iterator(); it.hasNext(); ) {
            FloatingText t = it.next();
            t.update();
            if (!t.isAlive()) it.remove();
        }
    }

    // Defense mode: an enemy reached the bottom. Shields and dashing don't help here.
    private void enemyGotThrough(Obstacle o) {
        if (gameState != GameState.PLAYING) return;
        int x = Math.max(24, Math.min(WIDTH - 24, o.centerX()));
        floatingTexts.add(new FloatingText("-1", x, HEIGHT - 16, new Color(255, 80, 80)));
        explosions.add(new ParticleExplosion(x, HEIGHT - 4, 14, o.getType().color()));
        leakFlashFrames = 20;
        player.takeDamage();
        shakeFrames = SHAKE_FRAMES;
        damageFlashFrames = DAMAGE_FLASH_FRAMES;
        checkGameOver();
    }

    private void checkGameOver() {
        if (player.getHealth() <= 0) {
            gameState = GameState.GAME_OVER;
            newHighScore = highScore().submit(score);
            input.resetOneTimeActions();
        }
    }

    private void hurtPlayer() {
        if (gameState != GameState.PLAYING) return;
        if (player.absorbWithShield()) {
            explosions.add(new ParticleExplosion(player.centerX(), player.centerY(), 12, PowerUpType.SHIELD.color));
            floatingTexts.add(new FloatingText("Shield!", player.centerX(), player.getY() - 10, PowerUpType.SHIELD.color));
            shakeFrames = SHAKE_FRAMES / 2;
            return;
        }
        explosions.add(new ParticleExplosion(player.centerX(), player.centerY()));
        player.takeDamage();
        shakeFrames = SHAKE_FRAMES;
        damageFlashFrames = DAMAGE_FLASH_FRAMES;
        checkGameOver();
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
        drawScene(g);
        if (settings.crtFilter) crtFilter.draw(g);
    }

    private void drawScene(Graphics g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        boolean frozen = gameState == GameState.PAUSED;
        for (Star s : stars) {
            if (!frozen) s.twinkle(HEIGHT);
            g.setColor(settings.rainbowStars ? s.getRainbowColor(uiFrames) : s.getColor());
            g.fillOval(s.getX(), s.getY(), 2, 2);
        }

        if (gameState == GameState.MENU) {
            drawMenu(g);
            return;
        }
        if (gameState == GameState.OPTIONS) {
            drawOptions(g);
            return;
        }

        // Screen shake: nudge the whole world, fading out over SHAKE_FRAMES
        int shakeX = 0, shakeY = 0;
        if (settings.screenShake && shakeFrames > 0 && gameState == GameState.PLAYING) {
            int strength = Math.max(1, SHAKE_STRENGTH * shakeFrames / SHAKE_FRAMES);
            shakeX = random.nextInt(strength * 2 + 1) - strength;
            shakeY = random.nextInt(strength * 2 + 1) - strength;
        }
        g.translate(shakeX, shakeY);

        drawDashTrail(g);
        if (gameState != GameState.GAME_OVER) {
            player.setThruster(settings.thruster);
            player.draw(g);
        }
        for (Projectile p : projectiles) p.draw(g);
        for (PowerUp p : powerUps) p.draw(g);
        for (Obstacle o : obstacles) o.draw(g);
        for (ParticleExplosion pe : explosions) pe.draw(g);
        for (FloatingText t : floatingTexts) t.draw(g);

        g.translate(-shakeX, -shakeY);

        // Red flash when you take a hit
        if (damageFlashFrames > 0) {
            g.setColor(new Color(255, 0, 0, 90 * damageFlashFrames / DAMAGE_FLASH_FRAMES));
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }

        if (mode() == GameMode.DEFENSE) drawDefenseLine(g);

        if (gameState != GameState.GAME_OVER) {
            HUD.draw(g, score, player.getHealth(), player.hasShield(), wave, scoreMultiplier(), multiplierPulse);
            drawActivePowerUps(g);
        }
        if (waveBannerFrames > 0 && gameState == GameState.PLAYING) drawWaveBanner(g);

        // Dim the action behind the Pause / Game Over screens so they're readable
        if (gameState == GameState.PAUSED || gameState == GameState.GAME_OVER) {
            g.setColor(new Color(0, 0, 0, 160));
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }
        if (gameState == GameState.PAUSED) drawPause(g);
        if (gameState == GameState.GAME_OVER) drawGameOver(g);
    }

    // ------------------------------------------------------------------
    // Screens
    // ------------------------------------------------------------------

    private static final Color TITLE_TOP = new Color(255, 240, 120);
    private static final Color TITLE_BOTTOM = new Color(255, 110, 30);
    private static final Color TITLE_SHADOW = new Color(120, 20, 50);
    private static final Color DIM = new Color(140, 140, 180);
    private static final Color GOLD = new Color(255, 215, 0);

    private boolean blinkOn() {
        return (uiFrames / 25) % 2 == 0;
    }

    // Big text with a drop shadow and a top-to-bottom color fade
    private void drawTitle(Graphics g, String text, int y, int scale, Color top, Color bottom) {
        int x = WIDTH / 2 - PixelFont.width(text, scale) / 2;
        PixelFont.draw(g, text, x, y + scale, scale, TITLE_SHADOW);
        PixelFont.drawGradient(g, text, x, y, scale, top, bottom);
    }

    private void drawMenu(Graphics g) {
        if (highScore().get() > 0) {
            PixelFont.drawCentered(g, "HI " + HUD.formatScore(highScore().get()), WIDTH / 2, 28, 2, GOLD);
        }

        drawTitle(g, "STAR FIRE", 96, 8, TITLE_TOP, TITLE_BOTTOM);

        // The ship and two enemies hovering
        int bob = (int) Math.round(Math.sin(uiFrames * 0.06) * 6);
        if (shipImage != null) {
            // Ship drawn at 2x (nearest-neighbor keeps the pixels sharp)
            int w = shipImage.getWidth() * 2, h = shipImage.getHeight() * 2;
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int sx = WIDTH / 2 - w / 2, sy = 238 - h / 2 + bob;
            Thruster.draw(g, settings.thruster, sx, sy, 2, uiFrames);
            g.drawImage(shipImage, sx, sy, w, h, null);
        }
        drawMenuEnemy(g, EnemyType.BASIC, 70, 206 - bob);
        drawMenuEnemy(g, EnemyType.ZIGZAG, WIDTH - 70 - 64, 206 - bob);

        if (blinkOn()) {
            PixelFont.drawCentered(g, "PRESS ENTER", WIDTH / 2, 376, 2, Color.WHITE);
        }

        // Controls, as key icons
        drawModePicker(g, 316);

        drawControlsRow(g, 410, Color.WHITE, Color.LIGHT_GRAY,
                new String[][]{{"←", "→"}, {"SPACE"}, {"↓"}},
                new String[]{"MOVE", "FIRE", "DASH"});
        drawControlsRow(g, 442, DIM, DIM,
                new String[][]{{"P"}, {"M"}, {"O"}},
                new String[]{"PAUSE", "MUSIC", "OPTIONS"});
    }

    private void drawMenuEnemy(Graphics g, EnemyType type, int x, int y) {
        BufferedImage img = sprites.get(type, 0, false);
        if (img == null) return;
        ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, x, y, 64, 64, null);
    }

    private static final int KEY_H = 22;

    private int keyWidth(String label) {
        return Math.max(KEY_H, PixelFont.width(label, 2) + 10);
    }

    // A row of "[key][key] ACTION" groups, centered
    private void drawControlsRow(Graphics g, int y, Color keyColor, Color labelColor,
                                 String[][] keys, String[] actions) {
        int groupGap = 22;
        int total = 0;
        for (int i = 0; i < keys.length; i++) {
            for (String k : keys[i]) total += keyWidth(k) + 4;
            total += 2 + PixelFont.width(actions[i], 2);
            if (i < keys.length - 1) total += groupGap;
        }

        Graphics2D g2d = (Graphics2D) g;
        int x = WIDTH / 2 - total / 2;
        for (int i = 0; i < keys.length; i++) {
            for (String k : keys[i]) {
                int w = keyWidth(k);
                g2d.setColor(new Color(keyColor.getRed(), keyColor.getGreen(), keyColor.getBlue(), 40));
                g2d.fillRoundRect(x, y, w, KEY_H, 6, 6);
                g2d.setColor(keyColor);
                g2d.drawRoundRect(x, y, w, KEY_H, 6, 6);
                PixelFont.drawCentered(g, k, x + w / 2 + 1, y + 4, 2, keyColor);
                x += w + 4;
            }
            x += 2;
            PixelFont.draw(g, actions[i], x, y + 4, 2, labelColor);
            x += PixelFont.width(actions[i], 2) + groupGap;
        }
    }

    // "<- CLASSIC ->" with the mode's one-line description under it
    private void drawModePicker(Graphics g, int y) {
        GameMode m = mode();
        int scale = 3;
        String name = m.label;
        int nameW = PixelFont.width(name, scale);
        PixelFont.drawCentered(g, name, WIDTH / 2, y, scale, m.color);
        int nudge = (uiFrames / 15) % 2; // arrows bob a pixel to hint they're pressable
        PixelFont.draw(g, "\u2190", WIDTH / 2 - nameW / 2 - 30 - nudge, y, scale, DIM);
        PixelFont.draw(g, "\u2192", WIDTH / 2 + nameW / 2 + 15 + nudge, y, scale, DIM);
        PixelFont.drawCentered(g, m.tagline, WIDTH / 2, y + 32, 2, DIM);
    }

    // Defense mode: the line enemies must not cross, glowing brighter when one gets through
    private void drawDefenseLine(Graphics g) {
        int pulse = (int) (40 + 25 * Math.sin(uiFrames * 0.08));
        int alpha = Math.min(255, pulse + leakFlashFrames * 10);
        g.setColor(new Color(255, 60, 70, alpha));
        g.fillRect(0, HEIGHT - 3, WIDTH, 3);
        g.setColor(new Color(255, 60, 70, alpha / 3));
        g.fillRect(0, HEIGHT - 9, WIDTH, 6);
    }

    private void drawPause(Graphics g) {
        drawTitle(g, "PAUSED", 150, 6, Color.WHITE, new Color(170, 170, 220));
        int y = 226;
        for (int i = 0; i < PAUSE_ITEMS.length; i++) {
            boolean selected = i == pauseIndex;
            String item = PAUSE_ITEMS[i];
            int w = PixelFont.width(item, 3);
            PixelFont.drawCentered(g, item, WIDTH / 2, y, 3, selected ? Color.WHITE : DIM);
            if (selected) PixelFont.draw(g, "→", WIDTH / 2 - w / 2 - 30, y, 3, GOLD);
            y += 36;
        }
        drawControlsRow(g, 380, DIM, DIM,
                new String[][]{{"↑", "↓"}, {"ENTER"}, {"P"}},
                new String[]{"SELECT", "OK", "RESUME"});
    }

    private void drawOptions(Graphics g) {
        drawTitle(g, "OPTIONS", 34, 5, TITLE_TOP, TITLE_BOTTOM);

        int y = 94;
        for (int i = 0; i < OPTION_LABELS.length; i++) {
            boolean selected = i == optionIndex;
            Color labelColor = selected ? Color.WHITE : DIM;
            if (selected) PixelFont.draw(g, "→", 44, y, 3, GOLD);
            PixelFont.draw(g, OPTION_LABELS[i], 74, y, 3, labelColor);

            String value = null;
            Color valueColor = null; // null = green ON / gray OFF
            switch (i) {
                case 0 -> value = settings.crtFilter ? "ON" : "OFF";
                case 1 -> value = settings.rainbowStars ? "ON" : "OFF";
                case 2 -> {
                    value = settings.thruster.label;
                    valueColor = settings.thruster == Thruster.Style.OFF ? DIM : settings.thruster.swatch(uiFrames);
                }
                case 3 -> {
                    value = settings.shotStyle == Projectile.Style.PIXEL ? "PIXEL" : "CLASSIC";
                    valueColor = labelColor;
                }
                case 4 -> {
                    value = settings.shotColor.label;
                    valueColor = settings.shotColor.color;
                }
                case 5 -> value = settings.screenShake ? "ON" : "OFF";
                default -> { }
            }
            if (value != null) {
                if (valueColor == null) valueColor = value.equals("ON") ? new Color(90, 230, 120) : new Color(110, 110, 140);
                PixelFont.drawRight(g, value, WIDTH - 50, y + 4, 2, valueColor);
            }
            y += i == OPTION_LABELS.length - 2 ? 44 : 34; // a little gap before BACK
        }

        // Live preview: the ship with its thruster, firing shots in the chosen style and color
        if (shipImage != null) {
            int sx = WIDTH / 2 - shipImage.getWidth() / 2, sy = 368;
            int noseY = sy + 10;
            for (int i = 0; i < 2; i++) {
                int shotY = noseY - 14 - ((uiFrames * 3 + i * 30) % 60);
                if (settings.shotStyle == Projectile.Style.PIXEL) {
                    Projectile.drawBolt(g, WIDTH / 2 - Projectile.BOLT_WIDTH / 2, shotY, settings.shotColor.color);
                } else {
                    Projectile.drawClassic(g, WIDTH / 2 - Projectile.CLASSIC_WIDTH / 2, shotY, settings.shotColor.color);
                }
            }
            Thruster.draw(g, settings.thruster, sx, sy, 1, uiFrames);
            g.drawImage(shipImage, sx, sy, null);
        }

        drawControlsRow(g, 462, DIM, DIM,
                new String[][]{{"↑", "↓"}, {"←", "→"}, {"ESC"}},
                new String[]{"SELECT", "CHANGE", "BACK"});
    }

    private void drawGameOver(Graphics g) {
        drawTitle(g, "GAME OVER", 100, 6, new Color(255, 110, 110), new Color(200, 20, 60));

        PixelFont.drawCentered(g, mode().label, WIDTH / 2, 160, 2, mode().color);
        PixelFont.drawCentered(g, "SCORE", WIDTH / 2, 186, 2, DIM);
        PixelFont.drawCentered(g, Integer.toString(score), WIDTH / 2, 208, 5, Color.WHITE);

        if (newHighScore) {
            if (blinkOn()) PixelFont.drawCentered(g, "NEW BEST!", WIDTH / 2, 268, 3, GOLD);
        } else {
            PixelFont.drawCentered(g, "BEST " + highScore().get(), WIDTH / 2, 272, 2, GOLD);
        }

        long secs = elapsedMillis() / 1000;
        String stats = "WAVE " + wave + "   " + (secs / 60) + ":" + String.format("%02d", secs % 60);
        PixelFont.drawCentered(g, stats, WIDTH / 2, 310, 2, DIM);

        if (blinkOn()) PixelFont.drawCentered(g, "PRESS R", WIDTH / 2, 370, 3, Color.WHITE);
    }

    // Timer bars for Rapid Fire / Spread Shot in the bottom-left corner
    private void drawActivePowerUps(Graphics g) {
        int y = HEIGHT - 22;
        Object[][] active = {
                {PowerUpType.RAPID, rapidFireFrames},
                {PowerUpType.SPREAD, spreadShotFrames},
        };
        for (Object[] a : active) {
            PowerUpType type = (PowerUpType) a[0];
            int frames = (int) a[1];
            if (frames <= 0) continue;
            PixelFont.draw(g, type.symbol, 12, y, 2, type.color);
            g.setColor(new Color(50, 50, 70));
            g.fillRect(28, y + 4, 60, 6);
            g.setColor(type.color);
            g.fillRect(28, y + 4, 60 * frames / type.duration, 6);
            int level = type == PowerUpType.SPREAD ? spreadLevel : rapidLevel;
            if (level > 1) PixelFont.draw(g, "x" + level, 94, y, 2, type.color);
            y -= 20;
        }
        if (music.isMuted()) {
            PixelFont.drawRight(g, "MUSIC OFF", WIDTH - 12, HEIGHT - 22, 2, new Color(90, 90, 120));
        }
    }

    private void drawWaveBanner(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        Composite original = g2d.getComposite();
        float alpha = Math.min(1f, waveBannerFrames / 30f);
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        drawTitle(g, "WAVE " + wave, 160, 6, TITLE_TOP, TITLE_BOTTOM);
        if (waveBannerEnemy != null) {
            EnemyType t = waveBannerEnemy;
            Color c = t.color();
            PixelFont.drawCentered(g, "NEW: " + t.displayName, WIDTH / 2, 222, 2, c);
        }
        g2d.setComposite(original);
    }

    private void drawDashTrail(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        Composite original = g2d.getComposite();
        for (AfterImage a : afterImages) {
            BufferedImage img = shipTints[a.hue];
            if (img == null) continue;
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, a.alpha) * 0.75f));
            g2d.drawImage(img, a.x, a.y, null);
        }
        g2d.setComposite(original);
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
        int x, y, hue;
        float alpha;
        AfterImage(int x, int y, int hue) {
            this.x = x;
            this.y = y;
            this.hue = hue;
            this.alpha = 1.0f;
        }
    }
}
