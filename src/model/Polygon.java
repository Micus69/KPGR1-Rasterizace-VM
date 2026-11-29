package model;

import java.util.ArrayList;
import java.util.List;

/** Stores polygon vertices in their order around the outline. */
public class Polygon {
    private final List<Point> vertices = new ArrayList<>();

    /** Appends a vertex after the current last vertex. */
    public void addVertex(Point vertex) {
        vertices.add(vertex);
    }

    public void insertVertex(int index, Point vertex) {
        vertices.add(index, vertex);
    }

    public void moveVertex(int index, Point vertex) {
        vertices.set(index, vertex);
    }

    /** Returns the nearest vertex index, or -1 for an empty polygon. */
    public int nearestVertexIndex(Point point) {
        int nearest = -1;
        double bestDistance = Double.POSITIVE_INFINITY;

        for (int i = 0; i < vertices.size(); i++) {
            Point vertex = vertices.get(i);
            double dx = (double) point.getX() - vertex.getX();
            double dy = (double) point.getY() - vertex.getY();
            double distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = i;
            }
        }

        return nearest;
    }

    /** Returns the position after the start of the nearest edge. */
    public int insertionIndex(Point point) {
        int count = vertices.size();
        if (count < 3) {
            return count;
        }

        int index = 1;
        double bestDistance = Double.POSITIVE_INFINITY;

        for (int i = 0; i < count; i++) {
            Point from = vertices.get(i);
            Point to = vertices.get((i + 1) % count);
            double distance = distanceToSegmentSquared(point, from, to);
            if (distance < bestDistance) {
                bestDistance = distance;
                index = i + 1;
            }
        }

        return index;
    }

    private static double distanceToSegmentSquared(Point point, Point from, Point to) {
        double edgeX = (double) to.getX() - from.getX();
        double edgeY = (double) to.getY() - from.getY();
        double pointX = (double) point.getX() - from.getX();
        double pointY = (double) point.getY() - from.getY();
        double lengthSquared = edgeX * edgeX + edgeY * edgeY;

        if (lengthSquared == 0) {
            return pointX * pointX + pointY * pointY;
        }

        // Clamp the projection to the segment's endpoints.
        double t = (pointX * edgeX + pointY * edgeY) / lengthSquared;
        t = Math.max(0, Math.min(1, t));
        double dx = pointX - t * edgeX;
        double dy = pointY - t * edgeY;
        return dx * dx + dy * dy;
    }

    /** Removes all stored vertices. */
    public void clear() {
        vertices.clear();
    }

    /**
     * Returns a read-only snapshot of the vertices.
     * The drawing code derives the edges from this order and closes the outline
     * by connecting the last vertex back to the first.
     */
    public List<Point> getVertices() {
        return List.copyOf(vertices);
    }
}