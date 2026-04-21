package appliedstorage.content.container.events;

import appliedstorage.core.model.StorageEntry;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.query.StorageQuery;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.inventory.container.events.ContainerEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StorageTerminalUpdateEvent extends ContainerEvent {
    private final StorageQuery query;
    private final List<StorageEntry> entries;
    private final int totalResults;
    private final int distinctEntries;
    private final long totalItems;
    private final int connectedWorkstations;
    private final List<String> availableCategories;
    private final List<String> availableCraftingTechs;

    public StorageTerminalUpdateEvent(StorageQuery query, List<StorageEntry> entries, int totalResults, int distinctEntries, long totalItems, int connectedWorkstations, List<String> availableCategories, List<String> availableCraftingTechs) {
        this.query = query;
        this.entries = Collections.unmodifiableList(new ArrayList<StorageEntry>(entries));
        this.totalResults = totalResults;
        this.distinctEntries = distinctEntries;
        this.totalItems = totalItems;
        this.connectedWorkstations = connectedWorkstations;
        this.availableCategories = Collections.unmodifiableList(new ArrayList<String>(availableCategories));
        this.availableCraftingTechs = Collections.unmodifiableList(new ArrayList<String>(availableCraftingTechs));
    }

    public StorageTerminalUpdateEvent(PacketReader reader) {
        this.query = StorageQuery.fromPacket(reader);
        int entryCount = reader.getNextShortUnsigned();
        List<StorageEntry> decodedEntries = new ArrayList<StorageEntry>(entryCount);
        for (int i = 0; i < entryCount; i++) {
            decodedEntries.add(new StorageEntry(StorageItemKey.fromPacket(reader), reader.getNextLong()));
        }
        this.entries = Collections.unmodifiableList(decodedEntries);
        this.totalResults = reader.getNextInt();
        this.distinctEntries = reader.getNextInt();
        this.totalItems = reader.getNextLong();
        this.connectedWorkstations = reader.getNextInt();
        this.availableCategories = readStrings(reader);
        this.availableCraftingTechs = readStrings(reader);
    }

    @Override
    public void write(PacketWriter writer) {
        query.write(writer);
        writer.putNextShortUnsigned(entries.size());
        for (StorageEntry entry : entries) {
            entry.getKey().write(writer);
            writer.putNextLong(entry.getTotalCount());
        }
        writer.putNextInt(totalResults);
        writer.putNextInt(distinctEntries);
        writer.putNextLong(totalItems);
        writer.putNextInt(connectedWorkstations);
        writeStrings(writer, availableCategories);
        writeStrings(writer, availableCraftingTechs);
    }

    public StorageQuery getQuery() {
        return query;
    }

    public List<StorageEntry> getEntries() {
        return entries;
    }

    public int getTotalResults() {
        return totalResults;
    }

    public int getDistinctEntries() {
        return distinctEntries;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public int getConnectedWorkstations() {
        return connectedWorkstations;
    }

    public List<String> getAvailableCategories() {
        return availableCategories;
    }

    public List<String> getAvailableCraftingTechs() {
        return availableCraftingTechs;
    }

    private static void writeStrings(PacketWriter writer, List<String> values) {
        writer.putNextShortUnsigned(values.size());
        for (String value : values) {
            writer.putNextString(value);
        }
    }

    private static List<String> readStrings(PacketReader reader) {
        int count = reader.getNextShortUnsigned();
        List<String> values = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) {
            values.add(reader.getNextString());
        }
        return Collections.unmodifiableList(values);
    }
}
