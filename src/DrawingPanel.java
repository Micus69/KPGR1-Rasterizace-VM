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

/** Handles drawing gestures and renders the current scene into a pixel buffer. */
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

    // Store the active gesture separately from confirmed geometry.
    private Point startPoint;
    private Point currentPoint;
    private boolean shiftDown;
    private BufferedImage raster;

    public DrawingPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            /** Starts a drawing gesture at the mouse position. */
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }

                // Let the panel receive keyboard events after the user clicks it.
                requestFocusInWindow();
                startPoint = new Point(event.getX(), event.getY());
                currentPoint = startPoint;
                shiftDown = event.isShiftDown();
                repaint();
            }

            /** Updates the preview as the cursor moves during a gesture. */
            @Override
            public void mouseDragged(MouseEvent event) {
                if (startPoint == null) {
                    return;
                }

                currentPoint = new Point(event.getX(), event.getY());
                shiftDown = event.isShiftDown();
                repaint();
            }

            /** Commits a vertex or a line segment when the button is released. */
            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1 || startPoint == null) {
                    return;
                }

                // Use the release position even if the mouse moved after the last drag event.
                Point releasePoint = new Point(event.getX(), event.getY());

                if (polygonMode) {
                    polygon.addVertex(pointOnCanvas(releasePoint));
                } else {
                    Point endPoint = resolveLineEnd(releasePoint, event.isShiftDown());
                    lines.add(new Line(startPoint, endPoint));
                }

                // Clear the preview after saving the confirmed geometry.
                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        // Update the preview when Shift changes, even if the mouse stays still.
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

    /** Redraws the confirmed geometry and the active preview into the raster. */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        // Reuse the image until the panel changes size.
        if (raster == null || raster.getWidth() != width
                || raster.getHeight() != height) {
            raster = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }

        // Clear the previous frame before drawing the scene again.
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

    /** Draws the polygon outline and the preview of the next vertex. */
    private void drawPolygon() {
        List<Point> vertices = polygon.getVertices();
        int count = vertices.size();
        Point preview = currentPoint == null ? null : pointOnCanvas(currentPoint);

        if (count == 0) {
            // The first vertex has no neighboring edges yet.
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

        // Draw edges between consecutive stored vertices.
        for (int i = 1; i < count; i++) {
            drawEdge(vertices.get(i - 1), vertices.get(i), LINE_COLOR);
        }

        if (preview != null) {
            // Route the outline through the preview vertex during the drag.
            drawEdge(last, preview, PREVIEW_COLOR);

            if (count >= 2) {
                drawEdge(preview, first, PREVIEW_COLOR);
            }
        } else if (count >= 3) {
            // Close the outline without storing the first vertex a second time.
            drawEdge(last, first, LINE_COLOR);
        }
    }

    /** Returns the endpoint used by both the preview and the confirmed line. */
    private Point resolveLineEnd(Point mousePosition, boolean constrain) {
        if (constrain) {
            return lineSnapper.snap(startPoint, mousePosition, getWidth(), getHeight());
        }

        return pointOnCanvas(mousePosition);
    }

    /** Clamps a mouse position to the canvas when dragging past its edges. */
    private Point pointOnCanvas(Point point) {
        int x = Math.max(0, Math.min(getWidth() - 1, point.getX()));
        int y = Math.max(0, Math.min(getHeight() - 1, point.getY()));
        return new Point(x, y);
    }

    /** Uses the same rasterizer for confirmed edges and previews. */
    private void drawEdge(Point from, Point to, int color) {
        rasterizer.draw(new Line(from, to), raster, color);
    }
}