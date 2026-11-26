import java.awt.image.BufferedImage;

public class BresenhamLineRasterizer {
    public void draw(Line line, BufferedImage image, int color) {
        int x = line.getStart().getX();
        int y = line.getStart().getY();
        int endX = line.getEnd().getX();
        int endY = line.getEnd().getY();

        int dx = Math.abs(endX - x);
        int dy = -Math.abs(endY - y);
        int stepX = x < endX ? 1 : -1;
        int stepY = y < endY ? 1 : -1;
        int error = dx + dy;

        while (true) {
            if (x >= 0 && x < image.getWidth()
                    && y >= 0 && y < image.getHeight()) {
                image.setRGB(x, y, color);
            }

            if (x == endX && y == endY) {
                break;
            }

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