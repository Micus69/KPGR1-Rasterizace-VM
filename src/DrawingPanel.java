import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class DrawingPanel extends JPanel {
    private final List<Line> lines = new ArrayList<>();
    private final BresenhamLineRasterizer rasterizer =
            new BresenhamLineRasterizer();

    private Point startPoint;
    private Point currentPoint;
    private BufferedImage raster;

    public DrawingPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }

                startPoint = pointOnCanvas(event);
                currentPoint = startPoint;
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (startPoint == null) {
                    return;
                }

                currentPoint = pointOnCanvas(event);
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1 || startPoint == null) {
                    return;
                }

                Point endPoint = pointOnCanvas(event);
                lines.add(new Line(startPoint, endPoint));

                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private Point pointOnCanvas(MouseEvent event) {
        int x = Math.max(0, Math.min(getWidth() - 1, event.getX()));
        int y = Math.max(0, Math.min(getHeight() - 1, event.getY()));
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
            Line preview = new Line(startPoint, currentPoint);
            rasterizer.draw(preview, raster, Color.BLUE.getRGB());
        }

        graphics.drawImage(raster, 0, 0, null);
    }
}