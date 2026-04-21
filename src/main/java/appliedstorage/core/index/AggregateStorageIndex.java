package appliedstorage.core.index;

import appliedstorage.core.model.StorageEntry;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.query.StorageQuery;
import appliedstorage.core.query.StorageQueryPage;
import appliedstorage.core.query.StorageSortMode;
import necesse.inventory.InventoryItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class AggregateStorageIndex {
    private static final Comparator<StorageEntry> NAME_ASC = Comparator.comparing(entry -> entry.getKey().getNormalizedDisplayName());
    private static final Comparator<StorageEntry> NAME_DESC = NAME_ASC.reversed();
    private static final Comparator<StorageEntry> QUANTITY_ASC = Comparator.comparingLong(StorageEntry::getTotalCount)
            .thenComparing(entry -> entry.getKey().getNormalizedDisplayName());
    private static final Comparator<StorageEntry> QUANTITY_DESC = QUANTITY_ASC.reversed();
    private static final Comparator<StorageEntry> CATEGORY_ASC = Comparator.comparing((StorageEntry entry) -> entry.getKey().getCategoryKey())
            .thenComparing(entry -> entry.getKey().getNormalizedDisplayName());

    private final Map<StorageItemKey, StorageEntry> entriesByKey = new HashMap<StorageItemKey, StorageEntry>();
    private long totalItemCount;

    public synchronized long add(InventoryItem item) {
        return add(item, item.getAmount());
    }

    public synchronized long add(InventoryItem item, long amount) {
        return add(StorageItemKey.fromInventoryItem(item), amount);
    }

    public synchronized long add(StorageItemKey key, long amount) {
        if (amount <= 0L) {
            StorageEntry current = entriesByKey.get(key);
            return current == null ? 0L : current.getTotalCount();
        }

        StorageEntry entry = entriesByKey.get(key);
        if (entry == null) {
            entry = new StorageEntry(key, 0L);
            entriesByKey.put(key, entry);
        }
        entry.add(amount);
        totalItemCount += amount;
        return entry.getTotalCount();
    }

    public synchronized long remove(InventoryItem item, long amount) {
        if (amount <= 0L) {
            return getCount(item);
        }

        StorageItemKey key = StorageItemKey.fromInventoryItem(item);
        StorageEntry entry = entriesByKey.get(key);
        if (entry == null) {
            return 0L;
        }

        long removed = Math.min(amount, entry.getTotalCount());
        entry.remove(removed);
        totalItemCount -= removed;
        if (entry.getTotalCount() <= 0L) {
            entriesByKey.remove(key);
            return 0L;
        }
        return entry.getTotalCount();
    }

    public synchronized long getCount(InventoryItem item) {
        StorageEntry entry = entriesByKey.get(StorageItemKey.fromInventoryItem(item));
        return entry == null ? 0L : entry.getTotalCount();
    }

    public synchronized boolean isEmpty() {
        return entriesByKey.isEmpty();
    }

    public synchronized int getDistinctEntryCount() {
        return entriesByKey.size();
    }

    public synchronized long getTotalItemCount() {
        return totalItemCount;
    }

    public synchronized Collection<StorageEntry> snapshotEntries() {
        return Collections.unmodifiableCollection(new ArrayList<StorageEntry>(entriesByKey.values()));
    }

    public synchronized StorageQueryPage query(StorageQuery query) {
        List<StorageEntry> filtered = new ArrayList<StorageEntry>(entriesByKey.values());
        filterInPlace(filtered, query);
        Collections.sort(filtered, getComparator(query.getSortMode()));

        int total = filtered.size();
        if (query.getOffset() >= total) {
            return new StorageQueryPage(Collections.<StorageEntry>emptyList(), total);
        }

        int toIndex = Math.min(total, query.getOffset() + query.getLimit());
        return new StorageQueryPage(new ArrayList<StorageEntry>(filtered.subList(query.getOffset(), toIndex)), total);
    }

    private static void filterInPlace(List<StorageEntry> entries, StorageQuery query) {
        Iterator<StorageEntry> iterator = entries.iterator();
        while (iterator.hasNext()) {
            StorageEntry entry = iterator.next();
            if (!query.getSearchTerm().isEmpty() && !entry.getKey().getNormalizedDisplayName().contains(query.getSearchTerm())) {
                iterator.remove();
                continue;
            }
            if (!query.getCategoryFilter().isEmpty() && !query.getCategoryFilter().equals(entry.getKey().getCategoryKey())) {
                iterator.remove();
            }
        }
    }

    private static Comparator<StorageEntry> getComparator(StorageSortMode sortMode) {
        switch (sortMode) {
            case NAME_DESC:
                return NAME_DESC;
            case QUANTITY_ASC:
                return QUANTITY_ASC;
            case QUANTITY_DESC:
                return QUANTITY_DESC;
            case CATEGORY_ASC:
                return CATEGORY_ASC;
            case NAME_ASC:
            default:
                return NAME_ASC;
        }
    }
}
