package appliedstorage.core.query;

import appliedstorage.core.model.StorageEntry;

import java.util.Collections;
import java.util.List;

public final class StorageQueryPage {
    private final List<StorageEntry> entries;
    private final int totalResults;

    public StorageQueryPage(List<StorageEntry> entries, int totalResults) {
        this.entries = Collections.unmodifiableList(entries);
        this.totalResults = totalResults;
    }

    public List<StorageEntry> getEntries() {
        return entries;
    }

    public int getTotalResults() {
        return totalResults;
    }
}
