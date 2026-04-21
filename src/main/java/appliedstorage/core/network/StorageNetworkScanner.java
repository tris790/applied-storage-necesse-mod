package appliedstorage.core.network;

import appliedstorage.content.entity.StorageBayObjectEntity;
import appliedstorage.content.entity.StorageTerminalObjectEntity;
import appliedstorage.core.index.AggregateStorageIndex;
import necesse.level.gameObject.container.CraftingStationObject;
import necesse.level.maps.Level;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public final class StorageNetworkScanner {
    private StorageNetworkScanner() {
    }

    public static StorageNetworkSnapshot scan(Level level, int startTileX, int startTileY) {
        AggregateStorageIndex index = new AggregateStorageIndex();
        Set<Point> visitedTiles = new HashSet<Point>();
        Set<Point> bayTiles = new HashSet<Point>();
        Set<Point> workstationTiles = new HashSet<Point>();
        Queue<Point> queue = new ArrayDeque<Point>();

        Point start = new Point(startTileX, startTileY);
        if (!isNetworkTile(level, start.x, start.y)) {
            return new StorageNetworkSnapshot(index, visitedTiles, bayTiles, workstationTiles);
        }

        queue.add(start);
        visitedTiles.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.remove();
            if (isBay(level, current.x, current.y)) {
                bayTiles.add(current);
                StorageBayObjectEntity bay = level.entityManager.getObjectEntity(current.x, current.y, StorageBayObjectEntity.class);
                if (bay != null) {
                    AggregateStorageIndex bayIndex = bay.snapshotAggregateIndex();
                    for (appliedstorage.core.model.StorageEntry entry : bayIndex.snapshotEntries()) {
                        index.add(entry.getKey(), entry.getTotalCount());
                    }
                }
            }

            for (Point offset : Level.adjacentGettersNotDiagonal) {
                int workstationX = current.x + offset.x;
                int workstationY = current.y + offset.y;
                if (!level.isTileWithinBounds(workstationX, workstationY)) {
                    continue;
                }
                if (level.getObject(workstationX, workstationY) instanceof CraftingStationObject) {
                    workstationTiles.add(new Point(workstationX, workstationY));
                }
            }

            for (Point offset : Level.adjacentGettersNotDiagonal) {
                int nextX = current.x + offset.x;
                int nextY = current.y + offset.y;
                if (!level.isTileWithinBounds(nextX, nextY) || !isNetworkTile(level, nextX, nextY)) {
                    continue;
                }
                Point next = new Point(nextX, nextY);
                if (visitedTiles.add(next)) {
                    queue.add(next);
                }
            }
        }

        return new StorageNetworkSnapshot(index, visitedTiles, bayTiles, workstationTiles);
    }

    private static boolean isNetworkTile(Level level, int tileX, int tileY) {
        return isCable(level, tileX, tileY) || isBay(level, tileX, tileY) || isTerminal(level, tileX, tileY);
    }

    private static boolean isCable(Level level, int tileX, int tileY) {
        return "storagecable".equals(level.getObject(tileX, tileY).getStringID());
    }

    private static boolean isBay(Level level, int tileX, int tileY) {
        return "storagebay".equals(level.getObject(tileX, tileY).getStringID());
    }

    private static boolean isTerminal(Level level, int tileX, int tileY) {
        return "storageterminal".equals(level.getObject(tileX, tileY).getStringID());
    }
}
