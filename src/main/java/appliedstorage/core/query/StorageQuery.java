package appliedstorage.core.query;

import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;

public final class StorageQuery {
    private final String searchTerm;
    private final String categoryFilter;
    private final StorageSortMode sortMode;
    private final int offset;
    private final int limit;

    public StorageQuery(String searchTerm, String categoryFilter, StorageSortMode sortMode, int offset, int limit) {
        this.searchTerm = searchTerm == null ? "" : searchTerm.trim().toLowerCase();
        this.categoryFilter = categoryFilter == null ? "" : categoryFilter;
        this.sortMode = sortMode == null ? StorageSortMode.NAME_ASC : sortMode;
        this.offset = Math.max(0, offset);
        this.limit = Math.max(1, limit);
    }

    public String getSearchTerm() {
        return searchTerm;
    }

    public String getCategoryFilter() {
        return categoryFilter;
    }

    public StorageSortMode getSortMode() {
        return sortMode;
    }

    public int getOffset() {
        return offset;
    }

    public int getLimit() {
        return limit;
    }

    public void write(PacketWriter writer) {
        writer.putNextString(searchTerm);
        writer.putNextString(categoryFilter);
        writer.putNextEnum(sortMode);
        writer.putNextInt(offset);
        writer.putNextInt(limit);
    }

    public static StorageQuery fromPacket(PacketReader reader) {
        return new StorageQuery(
                reader.getNextString(),
                reader.getNextString(),
                reader.getNextEnum(StorageSortMode.class),
                reader.getNextInt(),
                reader.getNextInt()
        );
    }
}
