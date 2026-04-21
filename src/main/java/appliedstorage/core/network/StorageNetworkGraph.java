package appliedstorage.core.network;

import java.awt.Point;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class StorageNetworkGraph {
    private final Map<Point, Set<Point>> adjacency = new HashMap<Point, Set<Point>>();

    public synchronized void addNode(Point point) {
        adjacency.putIfAbsent(copy(point), new HashSet<Point>());
    }

    public synchronized void removeNode(Point point) {
        Point key = copy(point);
        Set<Point> removed = adjacency.remove(key);
        if (removed == null) {
            return;
        }
        for (Set<Point> neighbors : adjacency.values()) {
            neighbors.remove(key);
        }
    }

    public synchronized void connect(Point first, Point second) {
        Point a = copy(first);
        Point b = copy(second);
        addNode(a);
        addNode(b);
        adjacency.get(a).add(b);
        adjacency.get(b).add(a);
    }

    public synchronized Set<Point> getNeighbors(Point point) {
        Set<Point> neighbors = adjacency.get(copy(point));
        if (neighbors == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(new HashSet<Point>(neighbors));
    }

    public synchronized int getNodeCount() {
        return adjacency.size();
    }

    private static Point copy(Point point) {
        return new Point(point);
    }
}
