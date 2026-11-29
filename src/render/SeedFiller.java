package render;

import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import model.Point;

public class SeedFiller {
    public enum Mode {
        BACKGROUND_COLOR,
        BOUNDARY_COLOR
    }

    public void fill(BufferedImage raster, BufferedImage fillLayer, Point seed,
                     int backgroundColor, int boundaryColor, int fillColor,
                     Mode mode) {
        int width = raster.getWidth();
        int height = raster.getHeight();
        int seedX = (int) seed.getX();
        int seedY = (int) seed.getY();

        if (seedX < 0 || seedX >= width || seedY < 0 || seedY >= height) {
            return;
        }

        boolean[] visited = new boolean[width * height];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        enqueue(seedY * width + seedX, visited, queue);

        while (!queue.isEmpty()) {
            int index = queue.removeFirst();

            // Convert the queue index back to pixel coordinates.
            int x = index % width;
            int y = index / width;
            int color = raster.getRGB(x, y);

            boolean canFill = switch (mode) {
                case BACKGROUND_COLOR -> color == backgroundColor;
                case BOUNDARY_COLOR -> color != boundaryColor;
            };

            if (!canFill) {
                continue;
            }

            fillLayer.setRGB(x, y, fillColor);

            // Expand only to the four neighbors inside the raster.
            if (x > 0) {
                enqueue(index - 1, visited, queue);
            }
            if (x < width - 1) {
                enqueue(index + 1, visited, queue);
            }
            if (y > 0) {
                enqueue(index - width, visited, queue);
            }
            if (y < height - 1) {
                enqueue(index + width, visited, queue);
            }
        }
    }

    private void enqueue(int index, boolean[] visited, ArrayDeque<Integer> queue) {
        if (!visited[index]) {
            // Mark pixels when queued so each pixel is processed at most once.
            visited[index] = true;
            queue.addLast(index);
        }
    }
}