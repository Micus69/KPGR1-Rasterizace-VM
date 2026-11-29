import java.util.ArrayList;
import java.util.List;

/** Stores polygon vertices in their order around the outline. */
public class Polygon {
    private final List<Point> vertices = new ArrayList<>();

    /** Appends a vertex after the current last vertex. */
    public void addVertex(Point vertex) {
        vertices.add(vertex);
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