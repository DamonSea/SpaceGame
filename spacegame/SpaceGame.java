package spacegame;

import javax.swing.*;

public class SpaceGame extends JFrame {
    public SpaceGame() {
        setTitle("Space Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        GamePanel panel = new GamePanel();
        add(panel);
        // Size the window around the 500x500 play area (setSize would include
        // the title bar, which cut off the bottom of the screen)
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        panel.requestFocusInWindow();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SpaceGame::new);
    }
}
