package appliedstorage.core.model;

public final class StorageEntry {
    private final StorageItemKey key;
    private long totalCount;

    public StorageEntry(StorageItemKey key, long totalCount) {
        this.key = key;
        this.totalCount = totalCount;
    }

    public StorageItemKey getKey() {
        return key;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void add(long delta) {
        totalCount += delta;
    }

    public void remove(long delta) {
        totalCount -= delta;
    }
}
