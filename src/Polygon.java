import java.util.ArrayList;
import java.util.List;

public class Polygon {
    private final List<Point> vertices = new ArrayList<>();

    public void addVertex(Point vertex) {
        vertices.add(vertex);
    }

    public List<Point> getVertices() {
        return List.copyOf(vertices);
    }
}