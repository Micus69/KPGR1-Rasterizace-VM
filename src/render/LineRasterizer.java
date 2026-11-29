package render;
import model.Line;

import java.awt.image.BufferedImage;

/** Draws a geometric line segment into a raster image. */
public interface LineRasterizer {
    void draw(Line line, BufferedImage image, int color);
}