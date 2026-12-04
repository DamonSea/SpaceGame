package spacegame;

import javax.swing.*;
import java.awt.*;

public class HUD {
    private final JLabel label;

    public HUD() {
        label = new JLabel();
        label.setForeground(Color.GREEN);
        label.setOpaque(false);
        label.setFont(new Font("Dialog", Font.PLAIN, 14));
        label.setBounds(10, 6, 480, 20);
    }

    public JLabel getLabel() {
        return label;
    }

    public void update(int score, int health, long elapsedTimeMillis, int wave) {
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < health; i++) hearts.append("♥");

        long seconds = elapsedTimeMillis / 1000;
        label.setText("Score: " + score + "    Health: " + hearts
                + "    Time: " + seconds + "s    Wave: " + wave);
    }
}
