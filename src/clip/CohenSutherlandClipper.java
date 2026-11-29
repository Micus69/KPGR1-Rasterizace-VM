package clip;

import model.Line;
import model.Point;

/** Clips line segments against an axis-aligned rectangular window. */
public class CohenSutherlandClipper {
    private static final int INSIDE = 0;
    private static final int LEFT = 1;
    private static final int RIGHT = 2;
    private static final int TOP = 4;
    private static final int BOTTOM = 8;

    private final int minX;
    private final int minY;
    private final int maxX;
    private final int maxY;

    public CohenSutherlandClipper(int minX, int minY, int maxX, int maxY) {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("Invalid clipping window bounds.");
        }

        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
    }

    /** Returns the clipped segment, or null if it misses the window. */
    public Line clip(Line line) {
        double x0 = line.getStart().getX();
        double y0 = line.getStart().getY();
        double x1 = line.getEnd().getX();
        double y1 = line.getEnd().getY();

        int startCode = outCode(x0, y0);
        int endCode = outCode(x1, y1);

        while (true) {
            if ((startCode | endCode) == INSIDE) {
                // Round only the final endpoints to raster coordinates.
                return new Line(
                        new Point((int) Math.round(x0), (int) Math.round(y0)),
                        new Point((int) Math.round(x1), (int) Math.round(y1))
                );
            }

            if ((startCode & endCode) != INSIDE) {
                // Both endpoints lie outside the same window boundary.
                return null;
            }

            boolean clipStart = startCode != INSIDE;
            int outsideCode = clipStart ? startCode : endCode;

            double x;
            double y;

            // Fix one coordinate to the boundary and interpolate the other.
            if ((outsideCode & TOP) != 0) {
                y = minY;
                x = x0 + (x1 - x0) * (y - y0) / (y1 - y0);
            } else if ((outsideCode & BOTTOM) != 0) {
                y = maxY;
                x = x0 + (x1 - x0) * (y - y0) / (y1 - y0);
            } else if ((outsideCode & RIGHT) != 0) {
                x = maxX;
                y = y0 + (y1 - y0) * (x - x0) / (x1 - x0);
            } else {
                x = minX;
                y = y0 + (y1 - y0) * (x - x0) / (x1 - x0);
            }

            // The intersection may still lie outside another boundary.
            if (clipStart) {
                x0 = x;
                y0 = y;
                startCode = outCode(x0, y0);
            } else {
                x1 = x;
                y1 = y;
                endCode = outCode(x1, y1);
            }
        }
    }

    /** Encodes the boundaries that the point lies beyond. */
    private int outCode(double x, double y) {
        int code = INSIDE;

        if (x < minX) {
            code |= LEFT;
        } else if (x > maxX) {
            code |= RIGHT;
        }

        // Screen y coordinates increase downward.
        if (y < minY) {
            code |= TOP;
        } else if (y > maxY) {
            code |= BOTTOM;
        }

        return code;
    }
}