package spacegame;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Visual options, saved to ~/.starfire/settings.properties so they stick
 * between games.
 */
public final class Settings {

    private static final Path FILE = Paths.get(System.getProperty("user.home"), ".starfire", "settings.properties");

    public boolean crtFilter = false;
    public boolean rainbowStars = false;
    public boolean screenShake = true;
    public Thruster.Style thruster = Thruster.Style.ORANGE;
    public GameMode mode = GameMode.CLASSIC; // last mode picked on the menu
    public Projectile.Style shotStyle = Projectile.Style.PIXEL;
    public Projectile.ShotColor shotColor = Projectile.ShotColor.GREEN;

    public Settings() {
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) {
                p.load(r);
            } catch (IOException ignored) {
                // unreadable file: keep the defaults
            }
        }
        crtFilter = Boolean.parseBoolean(p.getProperty("crtFilter", "false"));
        rainbowStars = Boolean.parseBoolean(p.getProperty("rainbowStars", "false"));
        screenShake = Boolean.parseBoolean(p.getProperty("screenShake", "true"));
        try {
            thruster = Thruster.Style.valueOf(p.getProperty("thruster", "ORANGE"));
        } catch (IllegalArgumentException e) {
            thruster = Thruster.Style.ORANGE;
        }
        try {
            shotStyle = Projectile.Style.valueOf(p.getProperty("shotStyle", "PIXEL"));
        } catch (IllegalArgumentException e) {
            shotStyle = Projectile.Style.PIXEL;
        }
        try {
            shotColor = Projectile.ShotColor.valueOf(p.getProperty("shotColor", "GREEN"));
        } catch (IllegalArgumentException e) {
            shotColor = Projectile.ShotColor.GREEN;
        }
        try {
            mode = GameMode.valueOf(p.getProperty("mode", "CLASSIC"));
        } catch (IllegalArgumentException e) {
            mode = GameMode.CLASSIC;
        }
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("crtFilter", Boolean.toString(crtFilter));
        p.setProperty("rainbowStars", Boolean.toString(rainbowStars));
        p.setProperty("screenShake", Boolean.toString(screenShake));
        p.setProperty("thruster", thruster.name());
        p.setProperty("mode", mode.name());
        p.setProperty("shotStyle", shotStyle.name());
        p.setProperty("shotColor", shotColor.name());
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                p.store(w, "Star Fire settings");
            }
        } catch (IOException e) {
            System.err.println("Could not save settings: " + e.getMessage());
        }
    }
}
