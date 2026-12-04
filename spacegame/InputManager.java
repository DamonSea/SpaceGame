package spacegame;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public class InputManager implements KeyListener {
    // Held keys (true as long as the key is down)
    private boolean leftPressed = false;
    private boolean rightPressed = false;
    private boolean firePressed = false;
    private boolean dashPressed = false;
    private boolean enterPressed = false;
    private boolean restartPressed = false;

    // One-shot keys (true once per key press, cleared when read)
    private boolean pauseTapped = false;
    private boolean muteTapped = false;

    // Every key press in order, for menus (Options screen navigation)
    private final ArrayDeque<Integer> taps = new ArrayDeque<>();
    private final Set<Integer> keysDown = new HashSet<>(); // so holding a key counts as one tap

    @Override
    public void keyPressed(KeyEvent e) {
        if (keysDown.add(e.getKeyCode()) && taps.size() < 16) taps.add(e.getKeyCode());
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> leftPressed = true;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> rightPressed = true;
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_SPACE -> firePressed = true;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> dashPressed = true;
            case KeyEvent.VK_ENTER -> enterPressed = true;
            case KeyEvent.VK_R -> restartPressed = true;
            case KeyEvent.VK_P, KeyEvent.VK_ESCAPE -> pauseTapped = true;
            case KeyEvent.VK_M -> muteTapped = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        keysDown.remove(e.getKeyCode());
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> leftPressed = false;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> rightPressed = false;
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_SPACE -> firePressed = false;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> dashPressed = false;
            case KeyEvent.VK_ENTER -> enterPressed = false;
            case KeyEvent.VK_R -> restartPressed = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    // Getters for GamePanel to use
    public boolean isLeftPressed() { return leftPressed; }
    public boolean isRightPressed() { return rightPressed; }
    public boolean isFirePressed() { return firePressed; }
    public boolean isDashPressed() { return dashPressed; }
    public boolean isEnterPressed() { return enterPressed; }
    public boolean isRestartPressed() { return restartPressed; }

    // Returns true once per press of P / Esc
    public boolean consumePause() {
        boolean t = pauseTapped;
        pauseTapped = false;
        return t;
    }

    // Returns true once per press of M
    public boolean consumeMute() {
        boolean t = muteTapped;
        muteTapped = false;
        return t;
    }

    // Next key pressed since the last call (or null). Used by menus.
    public Integer pollTap() {
        return taps.poll();
    }

    // Call when switching screens so a held key doesn't carry over
    public void resetOneTimeActions() {
        enterPressed = false;
        restartPressed = false;
        pauseTapped = false;
        muteTapped = false;
        taps.clear();
    }
}
