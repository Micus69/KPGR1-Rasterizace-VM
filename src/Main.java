import ui.DrawingPanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Creates the application window and attaches the drawing panel. */
public class Main {
    public static void main(String[] args) {
        // Create the Swing interface on the event dispatch thread.
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("KPGR1 – kreslení úsečky");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            window.add(new DrawingPanel());

            // Size the window according to the panel's preferred dimensions.
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}