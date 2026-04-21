package appliedstorage.core.storage;

public enum StorageDiskTier {
    TIER_1(1000L, "1,000"),
    TIER_2(10000L, "10,000"),
    TIER_3(Integer.MAX_VALUE, "2,147,483,647");

    private final long perTypeCapacity;
    private final String perTypeCapacityLabel;

    StorageDiskTier(long perTypeCapacity, String perTypeCapacityLabel) {
        this.perTypeCapacity = perTypeCapacity;
        this.perTypeCapacityLabel = perTypeCapacityLabel;
    }

    public long getPerTypeCapacity() {
        return perTypeCapacity;
    }

    public String getPerTypeCapacityLabel() {
        return perTypeCapacityLabel;
    }
}
