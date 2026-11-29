package ui;

import model.Point;

/** Finds the closest valid endpoint for a Shift-constrained line. */
public class LineSnapper {
    /**
     * Compares the nearest pixel on the horizontal, vertical, and two diagonal
     * lines through the start point. Each candidate stays inside the canvas.
     */
    public Point snap(Point start, Point mouse, int width, int height) {
        int x = start.getX();
        int y = start.getY();

        // Express the cursor position relative to the line's start.
        double dx = (double) mouse.getX() - x;
        double dy = (double) mouse.getY() - y;

        // Determine how far the endpoint can move before reaching each edge.
        int minDx = -x;
        int maxDx = width - 1 - x;
        int minDy = -y;
        int maxDy = height - 1 - y;

        // Project onto the diagonal where the x and y offsets are equal.
        int diagonalDown = clamp(
                Math.round((dx + dy) / 2.0),
                Math.max(minDx, minDy),
                Math.min(maxDx, maxDy)
        );

        // Project onto the diagonal where the x and y offsets have opposite signs.
        int diagonalUp = clamp(
                Math.round((dx - dy) / 2.0),
                Math.max(minDx, -maxDy),
                Math.min(maxDx, -minDy)
        );

        Point[] candidates = {
                new Point(clamp(mouse.getX(), 0, width - 1), y),
                new Point(x, clamp(mouse.getY(), 0, height - 1)),
                new Point(x + diagonalDown, y + diagonalDown),
                new Point(x + diagonalUp, y - diagonalUp)
        };

        Point nearest = candidates[0];
        double bestDistance = Double.POSITIVE_INFINITY;

        for (Point candidate : candidates) {
            double differenceX = (double) candidate.getX() - mouse.getX();
            double differenceY = (double) candidate.getY() - mouse.getY();

            // Squared distances preserve the order without a square root.
            double distanceSquared =
                    differenceX * differenceX + differenceY * differenceY;

            if (distanceSquared < bestDistance) {
                bestDistance = distanceSquared;
                nearest = candidate;
            }
        }

        return nearest;
    }

    /** Restricts a value to the inclusive range from min to max. */
    private int clamp(long value, int min, int max) {
        return (int) Math.max(min, Math.min(max, value));
    }
}