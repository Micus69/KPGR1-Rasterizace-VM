public class LineSnapper {
    public Point snap(Point start, Point mouse, int width, int height) {
        int x = start.getX();
        int y = start.getY();
        double dx = (double) mouse.getX() - x;
        double dy = (double) mouse.getY() - y;

        int minDx = -x;
        int maxDx = width - 1 - x;
        int minDy = -y;
        int maxDy = height - 1 - y;

        int diagonalDown = clamp(
                Math.round((dx + dy) / 2.0),
                Math.max(minDx, minDy),
                Math.min(maxDx, maxDy)
        );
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
            double distanceSquared =
                    differenceX * differenceX + differenceY * differenceY;

            if (distanceSquared < bestDistance) {
                bestDistance = distanceSquared;
                nearest = candidate;
            }
        }

        return nearest;
    }

    private int clamp(long value, int min, int max) {
        return (int) Math.max(min, Math.min(max, value));
    }
}