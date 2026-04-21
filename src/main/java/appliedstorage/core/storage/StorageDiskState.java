package appliedstorage.core.storage;

import appliedstorage.core.index.AggregateStorageIndex;
import appliedstorage.core.model.StorageItemKey;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class StorageDiskState {
    private final StorageDiskTier tier;
    private final int distinctTypeCapacity;
    private final Map<StorageItemKey, Long> countsByKey = new HashMap<StorageItemKey, Long>();
    private long totalItemCount;

    public StorageDiskState(StorageDiskTier tier, int distinctTypeCapacity) {
        this.tier = tier;
        this.distinctTypeCapacity = distinctTypeCapacity;
    }

    public StorageDiskTier getTier() {
        return tier;
    }

    public int getDistinctTypeCapacity() {
        return distinctTypeCapacity;
    }

    public long getTotalItemCount() {
        return totalItemCount;
    }

    public int getDistinctItemCount() {
        return countsByKey.size();
    }

    public boolean isEmpty() {
        return countsByKey.isEmpty();
    }

    public long getCount(StorageItemKey key) {
        Long count = countsByKey.get(key);
        return count == null ? 0L : count;
    }

    public boolean canStore(StorageItemKey key, long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (!countsByKey.containsKey(key) && countsByKey.size() >= distinctTypeCapacity) {
            return false;
        }
        return getCount(key) + amount <= tier.getPerTypeCapacity();
    }

    public long setCount(StorageItemKey key, long amount) {
        long previous = getCount(key);
        if (amount <= 0L) {
            countsByKey.remove(key);
        } else {
            countsByKey.put(key, Math.min(amount, tier.getPerTypeCapacity()));
        }
        totalItemCount += getCount(key) - previous;
        return getCount(key);
    }

    public long insert(StorageItemKey key, long amount) {
        if (amount <= 0L) {
            return 0L;
        }
        long current = getCount(key);
        long allowed = Math.min(amount, tier.getPerTypeCapacity() - current);
        if (allowed <= 0L) {
            return amount;
        }
        if (!countsByKey.containsKey(key) && countsByKey.size() >= distinctTypeCapacity) {
            return amount;
        }
        setCount(key, current + allowed);
        return amount - allowed;
    }

    public long remove(StorageItemKey key, long amount) {
        if (amount <= 0L) {
            return getCount(key);
        }
        long current = getCount(key);
        long next = Math.max(0L, current - amount);
        setCount(key, next);
        return next;
    }

    public Map<StorageItemKey, Long> snapshotCounts() {
        return Collections.unmodifiableMap(new HashMap<StorageItemKey, Long>(countsByKey));
    }

    public void addToIndex(AggregateStorageIndex index) {
        for (Map.Entry<StorageItemKey, Long> entry : countsByKey.entrySet()) {
            index.add(entry.getKey(), entry.getValue());
        }
    }

    public SaveData getSaveData(String name, int slot) {
        SaveData saveData = new SaveData(name);
        saveData.addInt("slot", slot);
        addContents(saveData);
        return saveData;
    }

    public SaveData getSaveData(String name) {
        SaveData saveData = new SaveData(name);
        addContents(saveData);
        return saveData;
    }

    private void addContents(SaveData saveData) {
        saveData.addEnum("tier", tier);
        saveData.addInt("distinctTypeCapacity", distinctTypeCapacity);
        for (Map.Entry<StorageItemKey, Long> entry : countsByKey.entrySet()) {
            SaveData entrySave = entry.getKey().getSaveData("ENTRY");
            entrySave.addLong("count", entry.getValue());
            saveData.addSaveData(entrySave);
        }
    }

    public static StorageDiskState fromLoadData(LoadData loadData) {
        StorageDiskState state = new StorageDiskState(
                loadData.getEnum(StorageDiskTier.class, "tier", StorageDiskTier.TIER_1),
                loadData.getInt("distinctTypeCapacity", 64)
        );
        for (LoadData entryLoad : loadData.getLoadDataByName("ENTRY")) {
            state.setCount(StorageItemKey.fromLoadData(entryLoad), entryLoad.getLong("count", 0L));
        }
        return state;
    }
}
