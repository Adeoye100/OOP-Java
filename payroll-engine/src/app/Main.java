package app;

import javax.swing.SwingUtilities;
import ui.MainFrame;

/**
 * Starts the Swing window on the event dispatch thread.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
