package appliedstorage.content.entity;

import appliedstorage.content.item.StorageDiskItem;
import appliedstorage.core.index.AggregateStorageIndex;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.storage.StorageDiskState;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.save.LoadData;
import necesse.entity.objectEntity.InventoryObjectEntity;
import necesse.inventory.InventoryItem;
import necesse.level.maps.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StorageBayObjectEntity extends InventoryObjectEntity {
    public static final int SLOT_COUNT = 8;
    private final List<StorageDiskState> diskStates;

    public StorageBayObjectEntity(Level level, int x, int y) {
        super(level, x, y, SLOT_COUNT);
        this.diskStates = new ArrayList<StorageDiskState>(Collections.nCopies(SLOT_COUNT, null));
        this.inventory.filter = this::isItemValid;
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);
        clearDiskStates();
        List<StorageDiskState> legacyStates = new ArrayList<StorageDiskState>(Collections.nCopies(SLOT_COUNT, null));
        for (LoadData stateLoad : save.getLoadDataByName("DISK_STATE")) {
            int slot = stateLoad.getInt("slot", -1);
            if (slot >= 0 && slot < SLOT_COUNT) {
                legacyStates.set(slot, StorageDiskState.fromLoadData(stateLoad));
            }
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            syncSlotState(slot, legacyStates.get(slot));
        }
    }

    @Override
    protected void onInventorySlotUpdated(int slot) {
        super.onInventorySlotUpdated(slot);
        syncSlotState(slot, null);
    }

    @Override
    public boolean isItemValid(int slot, InventoryItem item) {
        return item != null && item.item instanceof StorageDiskItem;
    }

    @Override
    public int getItemStackLimit(int slot, InventoryItem item) {
        return 1;
    }

    @Override
    public GameMessage getInventoryName() {
        return new StaticMessage("Storage Bay");
    }

    public StorageDiskState getDiskState(int slot) {
        return diskStates.get(slot);
    }

    public AggregateStorageIndex snapshotAggregateIndex() {
        AggregateStorageIndex index = new AggregateStorageIndex();
        for (StorageDiskState state : diskStates) {
            if (state != null) {
                state.addToIndex(index);
            }
        }
        return index;
    }

    public long insertItem(InventoryItem item, long amount) {
        StorageItemKey key = StorageItemKey.fromInventoryItem(item);
        long remaining = amount;

        for (int slot = 0; slot < SLOT_COUNT && remaining > 0L; slot++) {
            StorageDiskState state = diskStates.get(slot);
            if (state != null && state.getCount(key) > 0L) {
                long nextRemaining = state.insert(key, remaining);
                if (nextRemaining != remaining) {
                    persistSlotState(slot);
                }
                remaining = nextRemaining;
            }
        }

        for (int slot = 0; slot < SLOT_COUNT && remaining > 0L; slot++) {
            StorageDiskState state = diskStates.get(slot);
            if (state != null && state.getCount(key) == 0L) {
                long nextRemaining = state.insert(key, remaining);
                if (nextRemaining != remaining) {
                    persistSlotState(slot);
                }
                remaining = nextRemaining;
            }
        }

        return remaining;
    }

    public int extractItem(StorageItemKey key, int amount) {
        int remaining = amount;
        int extracted = 0;
        for (int slot = 0; slot < SLOT_COUNT && remaining > 0; slot++) {
            StorageDiskState state = diskStates.get(slot);
            if (state == null) {
                continue;
            }
            long before = state.getCount(key);
            if (before <= 0L) {
                continue;
            }
            int take = (int)Math.min((long)remaining, before);
            long after = state.remove(key, take);
            if (after != before) {
                persistSlotState(slot);
            }
            extracted += (int)(before - after);
            remaining -= (int)(before - after);
        }
        return extracted;
    }

    private void clearDiskStates() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            diskStates.set(slot, null);
        }
    }

    private void syncSlotState(int slot, StorageDiskState legacyState) {
        InventoryItem item = inventory.getItem(slot);
        if (item == null || !(item.item instanceof StorageDiskItem)) {
            diskStates.set(slot, null);
            return;
        }

        StorageDiskItem diskItem = (StorageDiskItem) item.item;
        StorageDiskState state = diskItem.readStoredState(item);
        if (state == null && isCompatibleState(diskItem, legacyState)) {
            state = legacyState;
        }
        if (state == null) {
            state = new StorageDiskState(diskItem.getTier(), diskItem.getDistinctTypeCapacity());
        }

        diskStates.set(slot, state);
        diskItem.writeStoredState(item, state);
    }

    private void persistSlotState(int slot) {
        InventoryItem item = inventory.getItem(slot);
        StorageDiskState state = diskStates.get(slot);
        if (item != null && item.item instanceof StorageDiskItem && state != null) {
            ((StorageDiskItem) item.item).writeStoredState(item, state);
        }
    }

    private boolean isCompatibleState(StorageDiskItem diskItem, StorageDiskState state) {
        return state != null
                && state.getTier() == diskItem.getTier()
                && state.getDistinctTypeCapacity() == diskItem.getDistinctTypeCapacity();
    }
}
