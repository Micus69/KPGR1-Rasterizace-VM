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
    private static final int LINE_COLOR = Color.BLACK.getRGB();
    private static final int PREVIEW_COLOR = Color.BLUE.getRGB();

    // Set to true to add polygon vertices or false to draw individual line segments.
    private final boolean polygonMode = true;

    private final Polygon polygon = new Polygon();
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

                Point releasePoint = new Point(event.getX(), event.getY());

                if (polygonMode) {
                    polygon.addVertex(pointOnCanvas(releasePoint));
                } else {
                    Point endPoint = resolveLineEnd(releasePoint, event.isShiftDown());
                    lines.add(new Line(startPoint, endPoint));
                }

                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);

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

        if (polygonMode) {
            drawPolygon();
        } else {
            for (Line line : lines) {
                rasterizer.draw(line, raster, LINE_COLOR);
            }

            if (startPoint != null && currentPoint != null) {
                Point endPoint = resolveLineEnd(currentPoint, shiftDown);
                drawEdge(startPoint, endPoint, PREVIEW_COLOR);
            }
        }

        graphics.drawImage(raster, 0, 0, null);
    }

    private void drawPolygon() {
        List<Point> vertices = polygon.getVertices();
        int count = vertices.size();
        Point preview = currentPoint == null ? null : pointOnCanvas(currentPoint);

        if (count == 0) {
            if (preview != null) {
                drawEdge(preview, preview, PREVIEW_COLOR);
            }
            return;
        }

        Point first = vertices.get(0);
        Point last = vertices.get(count - 1);

        if (count == 1) {
            drawEdge(first, first, LINE_COLOR);
        }

        for (int i = 1; i < count; i++) {
            drawEdge(vertices.get(i - 1), vertices.get(i), LINE_COLOR);
        }

        if (preview != null) {
            drawEdge(last, preview, PREVIEW_COLOR);

            if (count >= 2) {
                drawEdge(preview, first, PREVIEW_COLOR);
            }
        } else if (count >= 3) {
            drawEdge(last, first, LINE_COLOR);
        }
    }

    private Point resolveLineEnd(Point mousePosition, boolean constrain) {
        if (constrain) {
            return lineSnapper.snap(startPoint, mousePosition, getWidth(), getHeight());
        }

        return pointOnCanvas(mousePosition);
    }

    private Point pointOnCanvas(Point point) {
        int x = Math.max(0, Math.min(getWidth() - 1, point.getX()));
        int y = Math.max(0, Math.min(getHeight() - 1, point.getY()));
        return new Point(x, y);
    }

    private void drawEdge(Point from, Point to, int color) {
        rasterizer.draw(new Line(from, to), raster, color);
    }
}