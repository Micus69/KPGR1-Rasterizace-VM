import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class DrawingPanel extends JPanel {
    private final List<Line> lines = new ArrayList<>();
    private final BresenhamLineRasterizer rasterizer =
            new BresenhamLineRasterizer();
    private final LineSnapper lineSnapper = new LineSnapper();

    private Point startPoint;
    private Point currentPoint;
    private boolean shiftDown;
    private BufferedImage raster;

    public DrawingPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }

                requestFocusInWindow();

                startPoint = new Point(event.getX(), event.getY());
                currentPoint = startPoint;
                shiftDown = event.isShiftDown();
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (startPoint == null) {
                    return;
                }

                currentPoint = new Point(event.getX(), event.getY());
                shiftDown = event.isShiftDown();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1 || startPoint == null) {
                    return;
                }

                Point mousePosition = new Point(event.getX(), event.getY());
                Point endPoint = resolveEndPoint(mousePosition, event.isShiftDown());
                lines.add(new Line(startPoint, endPoint));

                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        // Překreslíme náhled i při změně Shiftu bez pohybu myši.
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.VK_SHIFT) {
                    shiftDown = true;
                    repaint();
                }
            }

            @Override
            public void keyReleased(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.VK_SHIFT) {
                    shiftDown = false;
                    repaint();
                }
            }
        });
    }

    private Point resolveEndPoint(Point mousePosition, boolean constrain) {
        if (constrain) {
            return lineSnapper.snap(startPoint, mousePosition, getWidth(), getHeight());
        }

        int x = Math.max(0, Math.min(getWidth() - 1, mousePosition.getX()));
        int y = Math.max(0, Math.min(getHeight() - 1, mousePosition.getY()));
        return new Point(x, y);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        if (raster == null || raster.getWidth() != width
                || raster.getHeight() != height) {
            raster = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }

        Graphics2D rasterGraphics = raster.createGraphics();
        rasterGraphics.setColor(getBackground());
        rasterGraphics.fillRect(0, 0, width, height);
        rasterGraphics.dispose();

        for (Line line : lines) {
            rasterizer.draw(line, raster, Color.BLACK.getRGB());
        }

        if (startPoint != null && currentPoint != null) {
            Point endPoint = resolveEndPoint(currentPoint, shiftDown);
            Line preview = new Line(startPoint, endPoint);
            rasterizer.draw(preview, raster, Color.BLUE.getRGB());
        }

        graphics.drawImage(raster, 0, 0, null);
    }
}