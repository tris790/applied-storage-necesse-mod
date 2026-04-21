package appliedstorage.content.entity;

import appliedstorage.core.network.StorageNetworkService;
import appliedstorage.core.network.StorageNetworkScanner;
import appliedstorage.core.network.StorageNetworkSnapshot;
import appliedstorage.core.query.StorageQuery;
import appliedstorage.core.query.StorageQueryPage;
import necesse.inventory.InventoryItem;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.level.maps.Level;

public class StorageTerminalObjectEntity extends ObjectEntity {
    public StorageTerminalObjectEntity(Level level, int x, int y) {
        super(level, "storageterminal", x, y);
    }

    @Override
    public void clientTick() {
    }

    @Override
    public void serverTick() {
    }

    public StorageNetworkSnapshot snapshotNetwork() {
        return StorageNetworkScanner.scan(getLevel(), tileX, tileY);
    }

    public StorageQueryPage query(StorageQuery query) {
        return new StorageNetworkService(getLevel(), tileX, tileY).query(query);
    }

    public long insertItem(InventoryItem item) {
        return new StorageNetworkService(getLevel(), tileX, tileY).insertItem(item);
    }

    public InventoryItem extractItem(appliedstorage.core.model.StorageItemKey key, int amount) {
        return new StorageNetworkService(getLevel(), tileX, tileY).extractItem(key, amount);
    }
}
