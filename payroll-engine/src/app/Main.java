package app;

import javax.swing.SwingUtilities;
import ui.MainFrame;

/**
 * Application entry point launching the Swing payroll UI on the Event Dispatch Thread.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
