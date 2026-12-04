package spacegame;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class SpaceGame extends JFrame {
    public SpaceGame() {
        setTitle("Star Fire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setAppIcon();

        GamePanel panel = new GamePanel();
        add(panel);
        // Size the window around the 500x500 play area (setSize would include
        // the title bar, which cut off the bottom of the screen)
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        panel.requestFocusInWindow();
    }

    // Window icon, plus the Dock icon on Mac when run from IntelliJ or the jar
    private void setAppIcon() {
        BufferedImage icon = Assets.loadImage("Images/app_icon.png");
        if (icon == null) return;
        setIconImage(icon);
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(icon);
            }
        } catch (UnsupportedOperationException | SecurityException ignored) {
            // not every system lets apps change their icon; the window icon is enough
        }
    }

    public static void main(String[] args) {
        // Show "Star Fire" in the Mac menu bar instead of the class name
        System.setProperty("apple.awt.application.name", "Star Fire");
        SwingUtilities.invokeLater(SpaceGame::new);
    }
}
