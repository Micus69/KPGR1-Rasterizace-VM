package render;

import model.Point;
import model.Polygon;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Fills a polygon using the even-odd rule on each raster row. */
public class ScanLineFiller {

    public void fill(Polygon polygon, BufferedImage raster, int color) {
        List<Point> vertices = polygon.getVertices();
        int count = vertices.size();

        if (count < 3) {
            return;
        }

        int minY = vertices.get(0).getY();
        int maxY = minY;

        for (Point vertex : vertices) {
            minY = Math.min(minY, vertex.getY());
            maxY = Math.max(maxY, vertex.getY());
        }

        int firstRow = Math.max(0, minY);
        int endRow = Math.min(raster.getHeight(), maxY);
        List<Double> intersections = new ArrayList<>();

        for (int y = firstRow; y < endRow; y++) {
            intersections.clear();

            // Sample through the center of each pixel row.
            double scanY = y + 0.5;

            for (int i = 0; i < count; i++) {
                Point from = vertices.get(i);
                Point to = vertices.get((i + 1) % count);

                int edgeMinY = Math.min(from.getY(), to.getY());
                int edgeMaxY = Math.max(from.getY(), to.getY());

                // Include the upper endpoint and exclude the lower one.
                // This also skips horizontal edges.
                if (scanY < edgeMinY || scanY >= edgeMaxY) {
                    continue;
                }

                // Interpolate the x coordinate where the edge crosses this row.
                double t = (scanY - from.getY())
                        / ((double) to.getY() - from.getY());
                double intersectionX = from.getX()
                        + t * ((double) to.getX() - from.getX());

                intersections.add(intersectionX);
            }

            intersections.sort(Double::compare);

            // Each pair marks an entry into and an exit from the polygon.
            for (int i = 0; i + 1 < intersections.size(); i += 2) {
                double left = intersections.get(i);
                double right = intersections.get(i + 1);

                // Fill pixels whose centers lie in [left, right).
                int firstX = Math.max(0, (int) Math.ceil(left - 0.5));
                int endX = Math.min(
                        raster.getWidth(), (int) Math.ceil(right - 0.5));

                for (int x = firstX; x < endX; x++) {
                    raster.setRGB(x, y, color);
                }
            }
        }
    }
}