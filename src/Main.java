import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("KPGR1 – kreslení úsečky");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            DrawingPanel drawingPanel = new DrawingPanel();
            window.add(drawingPanel);

            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}