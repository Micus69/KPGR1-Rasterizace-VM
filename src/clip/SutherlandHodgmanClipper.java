package clip;

import model.Point;
import model.Polygon;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.List;

/** Clips a closed polygon against a convex polygon using Sutherland–Hodgman. */
public class SutherlandHodgmanClipper {
    private static final double EPSILON = 1e-9;

    private record Vertex(double x, double y) { }

    private record EdgeFrame(Vertex origin, double alongX, double alongY,
                             double inwardX, double inwardY) {
        Vertex toLocal(Vertex vertex) {
            double dx = vertex.x() - origin.x();
            double dy = vertex.y() - origin.y();
            double distance = dx * inwardX + dy * inwardY;
            return new Vertex(dx * alongX + dy * alongY,
                    Math.abs(distance) <= EPSILON ? 0 : distance);
        }

        Vertex toWorld(double x, double y) {
            return new Vertex(origin.x() + x * alongX + y * inwardX,
                    origin.y() + x * alongY + y * inwardY);
        }
    }

    private final List<Vertex> window;
    private final double orientation;

    public SutherlandHodgmanClipper(List<Point> windowVertices) {
        window = List.copyOf(toVertices(windowVertices));
        if (window.size() < 5) {
            throw new IllegalArgumentException("The clipping window needs at least five vertices.");
        }

        orientation = Math.signum(twiceArea(window));
        if (orientation == 0) {
            throw new IllegalArgumentException("The clipping window needs a non-zero area.");
        }

        for (int i = 0; i < window.size(); i++) {
            Vertex from = window.get(i);
            Vertex to = window.get((i + 1) % window.size());

            for (Vertex vertex : window) {
                if (sideOfEdge(from, to, vertex) < 0) {
                    throw new IllegalArgumentException("The clipping window must be convex.");
                }
            }
        }
    }

    /** Returns the closed raster contours of the intersection. */
    public List<Polygon> clip(List<Point> polygonVertices) {
        List<Vertex> vertices = toVertices(polygonVertices);
        if (vertices.size() < 3) {
            return List.of();
        }

        List<List<Vertex>> contours = List.of(vertices);
        for (int i = 0; i < window.size() && !contours.isEmpty(); i++) {
            Vertex from = window.get(i);
            Vertex to = window.get((i + 1) % window.size());
            contours = clipAgainstEdge(contours, from, to);
        }

        return toRasterContours(contours);
    }

    private List<List<Vertex>> clipAgainstEdge(List<List<Vertex>> contours, Vertex from, Vertex to) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double length = Math.hypot(dx, dy);
        double alongX = dx / length;
        double alongY = dy / length;
        EdgeFrame frame = new EdgeFrame(from, alongX, alongY,
                -orientation * alongY, orientation * alongX);

        // In this frame the clipping edge is y = 0 and points inside have y >= 0.
        Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        for (List<Vertex> contour : contours) {
            appendClippedContour(path, contour, frame);
        }

        // All new boundary segments lie exactly on y = 0, so parts retraced by
        // the clipped walk cancel before separate contours return to world coordinates.
        PathIterator iterator = new Area(path).getPathIterator(null);
        List<List<Vertex>> result = new ArrayList<>();
        List<Vertex> contour = new ArrayList<>();
        double[] coordinates = new double[6];

        while (!iterator.isDone()) {
            switch (iterator.currentSegment(coordinates)) {
                case PathIterator.SEG_MOVETO, PathIterator.SEG_LINETO -> appendDistinct(
                        contour, frame.toWorld(coordinates[0], coordinates[1]));
                case PathIterator.SEG_CLOSE -> {
                    removeClosingDuplicate(contour);
                    if (contour.size() >= 3) {
                        result.add(contour);
                    }
                    contour = new ArrayList<>();
                }
            }
            iterator.next();
        }
        return result;
    }

    private static void appendClippedContour(Path2D path, List<Vertex> vertices, EdgeFrame frame) {
        List<Vertex> output = new ArrayList<>();
        Vertex previous = frame.toLocal(vertices.getLast());

        for (Vertex vertex : vertices) {
            Vertex current = frame.toLocal(vertex);

            if ((previous.y() >= 0) != (current.y() >= 0)) {
                double t = previous.y() / (previous.y() - current.y());
                appendDistinct(output, new Vertex(previous.x() + t * (current.x() - previous.x()), 0));
            }

            if (current.y() >= 0) {
                appendDistinct(output, current);
            }

            previous = current;
        }

        removeClosingDuplicate(output);
        if (output.size() < 3) {
            return;
        }

        path.moveTo(output.getFirst().x(), output.getFirst().y());
        for (int i = 1; i < output.size(); i++) {
            Vertex vertex = output.get(i);
            path.lineTo(vertex.x(), vertex.y());
        }
        path.closePath();
    }

    private double sideOfEdge(Vertex from, Vertex to, Vertex point) {
        double side = orientation * cross(from, to, point);
        return Math.abs(side) <= EPSILON ? 0 : side;
    }

    private static double cross(Vertex origin, Vertex a, Vertex b) {
        return (a.x() - origin.x()) * (b.y() - origin.y())
                - (a.y() - origin.y()) * (b.x() - origin.x());
    }

    private static double twiceArea(List<Vertex> vertices) {
        double sum = 0;
        Vertex origin = vertices.getFirst();

        for (int i = 1; i + 1 < vertices.size(); i++) {
            sum += cross(origin, vertices.get(i), vertices.get(i + 1));
        }

        return sum;
    }

    private static List<Vertex> toVertices(List<Point> points) {
        List<Vertex> vertices = new ArrayList<>();

        for (Point point : points) {
            appendDistinct(vertices, new Vertex(point.getX(), point.getY()));
        }

        removeClosingDuplicate(vertices);
        return vertices;
    }

    private static List<Polygon> toRasterContours(List<List<Vertex>> contours) {
        List<Polygon> result = new ArrayList<>();
        for (List<Vertex> contour : contours) {
            List<Vertex> rounded = new ArrayList<>();
            for (Vertex vertex : contour) {
                appendDistinct(rounded, new Vertex(Math.round(vertex.x()), Math.round(vertex.y())));
            }
            removeClosingDuplicate(rounded);
            if (rounded.size() < 3 || twiceArea(rounded) == 0) {
                continue;
            }

            Polygon polygon = new Polygon();
            for (Vertex vertex : rounded) {
                polygon.addVertex(new Point((int) vertex.x(), (int) vertex.y()));
            }
            result.add(polygon);
        }

        return result;
    }

    private static void appendDistinct(List<Vertex> vertices, Vertex vertex) {
        if (vertices.isEmpty() || !vertices.getLast().equals(vertex)) {
            vertices.add(vertex);
        }
    }

    private static void removeClosingDuplicate(List<Vertex> vertices) {
        if (vertices.size() > 1 && vertices.getFirst().equals(vertices.getLast())) {
            vertices.removeLast();
        }
    }
}