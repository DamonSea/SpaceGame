package spacegame;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

class ParticleExplosion {
    // Collection of particles forming the explosion
    private List<Particle> particles = new ArrayList<>();

    // Create a burst of particles at (x, y)
    public ParticleExplosion(int x, int y) {
        this(x, y, 20);
    }

    // Smaller bursts (e.g. a tank getting chipped) use fewer particles
    public ParticleExplosion(int x, int y, int count) {
        for (int i = 0; i < count; i++) {
            particles.add(new Particle(x, y));
        }
    }

    // A burst in a specific color (enemies explode in their own color)
    public ParticleExplosion(int x, int y, int count, Color color) {
        for (int i = 0; i < count; i++) {
            particles.add(new Particle(x, y, color));
        }
    }

    // Update all particles and remove dead ones
    public void update() {
        for (Particle p : particles) {
            p.update();
        }
        particles.removeIf(p -> !p.isAlive());
    }

    // Draw all particles
    public void draw(Graphics g) {
        for (Particle p : particles) {
            p.draw(g);
        }
    }

    // Check if explosion is still active (has live particles)
    public boolean isActive() {
        return !particles.isEmpty();
    }
}
