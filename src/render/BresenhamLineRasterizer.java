package render;
import model.Line;

import java.awt.image.BufferedImage;

/** Converts a line segment into pixels using Bresenham's algorithm. */
public class BresenhamLineRasterizer implements LineRasterizer {
    /** Draws both endpoints and the pixels between them into the image. */
    @Override
    public void draw(Line line, BufferedImage image, int color) {
        int x = line.getStart().getX();
        int y = line.getStart().getY();
        int endX = line.getEnd().getX();
        int endY = line.getEnd().getY();

        // Keep the coordinate distances separate from the direction of travel.
        int dx = Math.abs(endX - x);
        int dy = -Math.abs(endY - y);
        int stepX = x < endX ? 1 : -1;
        int stepY = y < endY ? 1 : -1;

        // The accumulated error determines when to step along each axis.
        int error = dx + dy;

        while (true) {
            // Only write pixels that lie inside the image.
            if (x >= 0 && x < image.getWidth()
                    && y >= 0 && y < image.getHeight()) {
                image.setRGB(x, y, color);
            }

            // Draw the endpoint before stopping. A zero-length line draws one pixel.
            if (x == endX && y == endY) {
                break;
            }

            // Use the same error value for both decisions.
            // Both conditions can be true, producing a diagonal step.
            int doubledError = 2 * error;

            if (doubledError >= dy) {
                error += dy;
                x += stepX;
            }

            if (doubledError <= dx) {
                error += dx;
                y += stepY;
            }
        }
    }
}