package ui;

import clip.CohenSutherlandClipper;
import clip.SutherlandHodgmanClipper;
import model.Line;
import model.Point;
import model.Polygon;
import render.BresenhamLineRasterizer;
import render.LineRasterizer;
import render.ScanLineFiller;
import render.SeedFiller;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Handles drawing gestures and renders the current scene into a raster buffer. */
public class DrawingPanel extends JPanel {
    private static final int LINE_COLOR = Color.BLACK.getRGB();
    private static final int PREVIEW_COLOR = Color.BLUE.getRGB();
    private static final int FILL_COLOR = new Color(64, 180, 110).getRGB();
    private static final int SCAN_LINE_COLOR = new Color(245, 180, 80).getRGB();
    private static final int CLIP_WINDOW_COLOR = Color.GRAY.getRGB();
    private static final int SOURCE_POLYGON_COLOR = Color.LIGHT_GRAY.getRGB();

    private static final int CLIP_MIN_X = 200;
    private static final int CLIP_MIN_Y = 150;
    private static final int CLIP_MAX_X = 600;
    private static final int CLIP_MAX_Y = 450;
    private static final List<Point> POLYGON_CLIP_WINDOW = List.of(
            new Point(400, 90),
            new Point(620, 245),
            new Point(535, 485),
            new Point(265, 485),
            new Point(180, 245)
    );

    // Set to true to add polygon vertices or false to draw individual line segments.
    private final boolean polygonMode = true;

    // Enable rectangular clipping in line mode.
    private final boolean lineClippingEnabled = true;

    // Enable convex window clipping in polygon mode.
    private final boolean polygonClippingEnabled = true;

    // Enable automatic scan-line filling for the confirmed polygon.
    private final boolean scanLineFillEnabled = true;

    // Choose whether seed fill follows the background color or stops at the boundary color.
    private final SeedFiller.Mode fillMode = SeedFiller.Mode.BACKGROUND_COLOR;

    private final Polygon polygon = new Polygon();
    private final List<Line> lines = new ArrayList<>();
    private final LineRasterizer rasterizer = new BresenhamLineRasterizer();
    private final LineSnapper lineSnapper = new LineSnapper();
    private final SeedFiller seedFiller = new SeedFiller();
    private final ScanLineFiller scanLineFiller = new ScanLineFiller();
    private final CohenSutherlandClipper lineClipper =
            new CohenSutherlandClipper(CLIP_MIN_X, CLIP_MIN_Y, CLIP_MAX_X, CLIP_MAX_Y);
    private final SutherlandHodgmanClipper polygonClipper =
            new SutherlandHodgmanClipper(POLYGON_CLIP_WINDOW);

    // Store the active gesture separately from confirmed geometry.
    private Point startPoint;
    private Point currentPoint;
    private boolean shiftDown;
    private int draggedVertexIndex = -1;
    private boolean rightButtonDown;
    private boolean rightButtonDragged;

    // The raster holds the current frame. The transparent layer keeps seed fills.
    private BufferedImage raster;
    private BufferedImage fillLayer;

    public DrawingPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        setFocusable(true);

        registerClearShortcut();
        registerMouseHandlers();
        registerShiftHandling();
    }

    private void registerClearShortcut() {
        String clearAction = "clearCanvas";
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_C, 0), clearAction);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.SHIFT_DOWN_MASK), clearAction);
        getActionMap().put(clearAction, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                clearCanvas();
            }
        });
    }

    private void registerMouseHandlers() {
        MouseAdapter mouse = new MouseAdapter() {
            /** Starts drawing, selects a vertex for editing, or fills in line mode. */
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON3) {
                    if (startPoint == null && !rightButtonDown) {
                        Point pressed = new Point(event.getX(), event.getY());
                        if (polygonMode) {
                            rightButtonDown = true;
                            draggedVertexIndex = polygon.nearestVertexIndex(pressed);
                        } else {
                            fillAt(pressed);
                        }
                    }
                    return;
                }

                if (event.getButton() != MouseEvent.BUTTON1 || rightButtonDown) {
                    return;
                }

                // Let the panel receive Shift events after the user clicks it.
                requestFocusInWindow();
                startPoint = new Point(event.getX(), event.getY());
                currentPoint = startPoint;
                shiftDown = event.isShiftDown();
                repaint();
            }

            /** Updates the preview as the cursor moves during a gesture. */
            @Override
            public void mouseDragged(MouseEvent event) {
                if (rightButtonDown) {
                    rightButtonDragged = true;
                    moveDraggedVertex(new Point(event.getX(), event.getY()));
                    return;
                }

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
                if (event.getButton() == MouseEvent.BUTTON3 && rightButtonDown) {
                    Point releasePoint = new Point(event.getX(), event.getY());
                    if (rightButtonDragged) {
                        moveDraggedVertex(releasePoint);
                    } else {
                        fillAt(releasePoint);
                    }
                    endVertexDrag();
                    return;
                }

                if (event.getButton() != MouseEvent.BUTTON1 || startPoint == null) {
                    return;
                }

                // Use the release position as the final cursor position.
                Point releasePoint = new Point(event.getX(), event.getY());

                if (polygonMode) {
                    Point vertex = pointOnCanvas(releasePoint);
                    polygon.insertVertex(polygon.insertionIndex(vertex), vertex);
                } else {
                    Point endPoint = resolveLineEnd(releasePoint, event.isShiftDown());

                    // Preserve the original segment and clip its visible copy when drawing.
                    lines.add(new Line(startPoint, endPoint));
                }

                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** Updates the preview when Shift changes, even if the mouse stays still. */
    private void registerShiftHandling() {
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

    private void moveDraggedVertex(Point point) {
        if (draggedVertexIndex >= 0) {
            polygon.moveVertex(draggedVertexIndex, pointOnCanvas(point));
            repaint();
        }
    }

    private void endVertexDrag() {
        draggedVertexIndex = -1;
        rightButtonDown = false;
        rightButtonDragged = false;
    }

    private void clearCanvas() {
        lines.clear();
        polygon.clear();
        startPoint = null;
        currentPoint = null;
        shiftDown = false;
        endVertexDrag();
        raster = null;
        fillLayer = null;
        repaint();
    }

    /** Displays the current raster on the panel. */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        if (renderRaster()) {
            graphics.drawImage(raster, 0, 0, null);
        }
    }

    /** Fills the connected region that contains the seed pixel. */
    private void fillAt(Point seed) {
        // Render the confirmed scene so the filler reads the current pixel colors.
        if (!renderRaster()) {
            return;
        }

        seedFiller.fill(
                raster, fillLayer, seed,
                getBackground().getRGB(), LINE_COLOR, FILL_COLOR,
                fillMode
        );

        repaint();
    }

    /** Composes the background, fills, outlines, and active preview. */
    private boolean renderRaster() {
        int width = getWidth();
        int height = getHeight();

        if (width <= 0 || height <= 0) {
            return false;
        }

        // Reuse the frame buffer until the panel changes size.
        if (raster == null || raster.getWidth() != width
                || raster.getHeight() != height) {
            raster = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }

        ensureFillLayer(width, height);

        // Paint the background and saved seed fills before drawing geometry.
        Graphics2D rasterGraphics = raster.createGraphics();
        rasterGraphics.setColor(getBackground());
        rasterGraphics.fillRect(0, 0, width, height);
        rasterGraphics.drawImage(fillLayer, 0, 0, null);
        rasterGraphics.dispose();

        if (polygonMode) {
            drawPolygonScene();
        } else {
            drawLineScene();
        }

        return true;
    }

    private void drawPolygonScene() {
        if (polygonClippingEnabled) {
            drawClippedPolygon();
            return;
        }

        if (scanLineFillEnabled) {
            scanLineFiller.fill(polygon, raster, SCAN_LINE_COLOR);
        }
        drawPolygon(LINE_COLOR, PREVIEW_COLOR);
    }

    private void drawLineScene() {
        if (lineClippingEnabled) {
            drawClipWindow();
        }

        for (Line line : lines) {
            drawLineInCurrentMode(line, LINE_COLOR);
        }

        if (startPoint != null && currentPoint != null) {
            // Resolve Shift snapping before clipping the preview.
            Point endPoint = resolveLineEnd(currentPoint, shiftDown);
            Line preview = new Line(startPoint, endPoint);
            drawLineInCurrentMode(preview, PREVIEW_COLOR);
        }
    }

    /** Applies the clipping rule to confirmed segments and previews. */
    private void drawLineInCurrentMode(Line line, int color) {
        Line visibleLine = lineClippingEnabled ? lineClipper.clip(line) : line;

        if (visibleLine != null) {
            rasterizer.draw(visibleLine, raster, color);
        }
    }

    /** Draws the window using the same bounds as the clipping algorithm. */
    private void drawClipWindow() {
        Point topLeft = new Point(CLIP_MIN_X, CLIP_MIN_Y);
        Point topRight = new Point(CLIP_MAX_X, CLIP_MIN_Y);
        Point bottomRight = new Point(CLIP_MAX_X, CLIP_MAX_Y);
        Point bottomLeft = new Point(CLIP_MIN_X, CLIP_MAX_Y);

        drawEdge(topLeft, topRight, CLIP_WINDOW_COLOR);
        drawEdge(topRight, bottomRight, CLIP_WINDOW_COLOR);
        drawEdge(bottomRight, bottomLeft, CLIP_WINDOW_COLOR);
        drawEdge(bottomLeft, topLeft, CLIP_WINDOW_COLOR);
    }

    /** Expands the transparent fill layer while preserving existing fills. */
    private void ensureFillLayer(int width, int height) {
        if (fillLayer == null) {
            fillLayer = new BufferedImage(
                    width, height, BufferedImage.TYPE_INT_ARGB);
            return;
        }

        if (fillLayer.getWidth() >= width && fillLayer.getHeight() >= height) {
            return;
        }

        int layerWidth = Math.max(width, fillLayer.getWidth());
        int layerHeight = Math.max(height, fillLayer.getHeight());

        BufferedImage largerLayer = new BufferedImage(
                layerWidth, layerHeight, BufferedImage.TYPE_INT_ARGB);

        Graphics2D layerGraphics = largerLayer.createGraphics();
        layerGraphics.drawImage(fillLayer, 0, 0, null);
        layerGraphics.dispose();

        fillLayer = largerLayer;
    }

    /** Draws the original polygon as a guide and the clipped contours above it. */
    private void drawClippedPolygon() {
        List<Point> vertices = polygon.getVertices();
        List<Polygon> clipped = polygonClipper.clip(vertices);

        if (scanLineFillEnabled) {
            fillClippedContours(clipped);
        }

        drawPolygon(SOURCE_POLYGON_COLOR, SOURCE_POLYGON_COLOR);
        drawClosedOutline(POLYGON_CLIP_WINDOW, CLIP_WINDOW_COLOR);
        for (Polygon contour : clipped) {
            drawClosedOutline(contour.getVertices(), LINE_COLOR);
        }

        if (currentPoint != null && vertices.size() >= 2) {
            List<Point> preview = new ArrayList<>(vertices);
            Point vertex = pointOnCanvas(currentPoint);
            preview.add(polygon.insertionIndex(vertex), vertex);

            for (Polygon contour : polygonClipper.clip(preview)) {
                drawClosedOutline(contour.getVertices(), PREVIEW_COLOR);
            }
        }
    }

    private void fillClippedContours(List<Polygon> contours) {
        if (contours.isEmpty()) {
            return;
        }

        Polygon fillPath = new Polygon();
        Point anchor = contours.getFirst().getVertices().getFirst();

        for (Polygon contour : contours) {
            List<Point> vertices = contour.getVertices();
            Point first = vertices.getFirst();
            Point bend = new Point(anchor.getX(), first.getY());

            // The bridge is traversed in both directions, so it adds no filled area.
            fillPath.addVertex(anchor);
            fillPath.addVertex(bend);
            for (Point vertex : vertices) {
                fillPath.addVertex(vertex);
            }
            fillPath.addVertex(first);
            fillPath.addVertex(bend);
        }

        scanLineFiller.fill(fillPath, raster, SCAN_LINE_COLOR);
    }

    private void drawClosedOutline(List<Point> vertices, int color) {
        for (int i = 0; i < vertices.size(); i++) {
            drawEdge(vertices.get(i), vertices.get((i + 1) % vertices.size()), color);
        }
    }

    /** Draws the polygon outline and the preview of the next vertex. */
    private void drawPolygon(int lineColor, int previewColor) {
        List<Point> vertices = polygon.getVertices();
        int count = vertices.size();
        Point preview = currentPoint == null ? null : pointOnCanvas(currentPoint);

        if (count == 0) {
            // The first vertex has no neighboring edges yet.
            if (preview != null) {
                drawEdge(preview, preview, previewColor);
            }
            return;
        }

        Point first = vertices.get(0);
        Point last = vertices.get(count - 1);
        int insertionIndex = preview == null ? -1 : polygon.insertionIndex(preview);

        if (count == 1) {
            drawEdge(first, first, lineColor);
        }

        // Draw edges between consecutive stored vertices.
        for (int i = 1; i < count; i++) {
            if (i != insertionIndex) {
                drawEdge(vertices.get(i - 1), vertices.get(i), lineColor);
            }
        }

        if (count >= 3 && insertionIndex != count) {
            drawEdge(last, first, lineColor);
        }

        if (preview != null) {
            drawEdge(vertices.get(insertionIndex - 1), preview, previewColor);
            if (count >= 2) {
                drawEdge(preview, vertices.get(insertionIndex % count), previewColor);
            }
        }
    }

    /** Returns the endpoint used by both the preview and the confirmed line. */
    private Point resolveLineEnd(Point mousePosition, boolean constrain) {
        if (constrain) {
            return lineSnapper.snap(startPoint, mousePosition, getWidth(), getHeight());
        }

        return pointOnCanvas(mousePosition);
    }

    /** Clamps a mouse position to the visible canvas. */
    private Point pointOnCanvas(Point point) {
        int x = Math.max(0, Math.min(getWidth() - 1, point.getX()));
        int y = Math.max(0, Math.min(getHeight() - 1, point.getY()));
        return new Point(x, y);
    }

    /** Rasterizes polygon edges and window borders directly. */
    private void drawEdge(Point from, Point to, int color) {
        rasterizer.draw(new Line(from, to), raster, color);
    }
}