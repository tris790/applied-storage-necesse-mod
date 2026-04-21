package appliedstorage.core.network;

import appliedstorage.core.index.AggregateStorageIndex;

import java.awt.Point;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class StorageNetworkSnapshot {
    private final AggregateStorageIndex index;
    private final Set<Point> visitedTiles;
    private final Set<Point> bayTiles;
    private final Set<Point> workstationTiles;

    public StorageNetworkSnapshot(AggregateStorageIndex index, Set<Point> visitedTiles, Set<Point> bayTiles, Set<Point> workstationTiles) {
        this.index = index;
        this.visitedTiles = Collections.unmodifiableSet(new HashSet<Point>(visitedTiles));
        this.bayTiles = Collections.unmodifiableSet(new HashSet<Point>(bayTiles));
        this.workstationTiles = Collections.unmodifiableSet(new HashSet<Point>(workstationTiles));
    }

    public AggregateStorageIndex getIndex() {
        return index;
    }

    public Set<Point> getVisitedTiles() {
        return visitedTiles;
    }

    public Set<Point> getBayTiles() {
        return bayTiles;
    }

    public Set<Point> getWorkstationTiles() {
        return workstationTiles;
    }
}
