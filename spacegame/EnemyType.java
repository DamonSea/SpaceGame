package spacegame;

/**
 * Every kind of enemy, all using recolors of the angry guy sprite.
 *
 * hue        recolor target (0-1 on the color wheel), or -1 to keep the original red
 * health     hits needed to destroy it
 * speed      fall speed multiplier (1.0 = normal)
 * points     score for destroying it
 * size       drawn size in pixels (64 = sprite sheet size, 32 = exactly half)
 * unlockWave first wave it can appear in
 * weight     how often it spawns compared to the others
 */
public enum EnemyType {
    BASIC     ("Angry Guy",  -1f,   1, 1.00, 10, 64, 1, 10),
    ZIGZAG    ("Zigzagger",  0.33f, 1, 0.90, 20, 64, 2, 6),
    TANK      ("Tank",       0.77f, 3, 0.60, 50, 64, 3, 3),
    SHOOTER   ("Shooter",    0.07f, 1, 0.55, 30, 64, 4, 3),
    SPLITTER  ("Splitter",   0.50f, 1, 0.90, 20, 64, 5, 4),
    MINI      ("Mini",       0.50f, 1, 1.60, 10, 32, Integer.MAX_VALUE, 0); // only spawned by Splitters

    public final String displayName;
    public final float hue;
    public final int health;
    public final double speed;
    public final int points;
    public final int size;
    public final int unlockWave;
    public final int weight;

    // Main color of this enemy, used for its explosion and its name on the wave banner
    public java.awt.Color color() {
        return hue < 0 ? new java.awt.Color(225, 45, 55) : java.awt.Color.getHSBColor(hue, 0.8f, 1f);
    }

    EnemyType(String displayName, float hue, int health, double speed,
              int points, int size, int unlockWave, int weight) {
        this.displayName = displayName;
        this.hue = hue;
        this.health = health;
        this.speed = speed;
        this.points = points;
        this.size = size;
        this.unlockWave = unlockWave;
        this.weight = weight;
    }
}
