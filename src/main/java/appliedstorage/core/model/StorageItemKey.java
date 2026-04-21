package appliedstorage.core.model;

import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.inventory.InventoryItem;

import java.util.Locale;
import java.util.Objects;

public final class StorageItemKey {
    private final String itemStringId;
    private final String metadataFingerprint;
    private final String displayName;
    private final String normalizedDisplayName;
    private final String categoryKey;
    private final String prototypeSaveScript;

    public StorageItemKey(String itemStringId, String metadataFingerprint, String displayName, String categoryKey, String prototypeSaveScript) {
        this.itemStringId = itemStringId;
        this.metadataFingerprint = metadataFingerprint;
        this.displayName = displayName;
        this.normalizedDisplayName = displayName.toLowerCase(Locale.ROOT);
        this.categoryKey = categoryKey;
        this.prototypeSaveScript = prototypeSaveScript;
    }

    public static StorageItemKey fromInventoryItem(InventoryItem item) {
        GNDItemMap gndData = item.getGndData();
        String metadataFingerprint = gndData == null || gndData.isDefault() ? "" : gndData.toString();
        return new StorageItemKey(
                item.item.getStringID(),
                metadataFingerprint,
                item.getItemDisplayName(),
                item.item.getClass().getSimpleName(),
                item.copy(1).getSaveData("ITEM").getScript()
        );
    }

    public String getItemStringId() {
        return itemStringId;
    }

    public String getMetadataFingerprint() {
        return metadataFingerprint;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getNormalizedDisplayName() {
        return normalizedDisplayName;
    }

    public String getCategoryKey() {
        return categoryKey;
    }

    public String getPrototypeSaveScript() {
        return prototypeSaveScript;
    }

    public InventoryItem toInventoryItem(int amount) {
        InventoryItem item = InventoryItem.fromLoadData(new LoadData(prototypeSaveScript));
        item.setAmount(amount);
        return item;
    }

    public SaveData getSaveData(String name) {
        SaveData saveData = new SaveData(name);
        saveData.addUnsafeString("itemStringId", itemStringId);
        saveData.addSafeString("metadataFingerprint", metadataFingerprint);
        saveData.addSafeString("displayName", displayName);
        saveData.addSafeString("categoryKey", categoryKey);
        saveData.addSafeString("prototypeSaveScript", prototypeSaveScript);
        return saveData;
    }

    public static StorageItemKey fromLoadData(LoadData loadData) {
        return new StorageItemKey(
                loadData.getUnsafeString("itemStringId"),
                loadData.getSafeString("metadataFingerprint", ""),
                loadData.getSafeString("displayName", loadData.getUnsafeString("itemStringId", "unknown")),
                loadData.getSafeString("categoryKey", ""),
                loadData.getSafeString("prototypeSaveScript", "")
        );
    }

    public void write(PacketWriter writer) {
        writer.putNextString(itemStringId);
        writer.putNextString(metadataFingerprint);
        writer.putNextString(displayName);
        writer.putNextString(categoryKey);
        writer.putNextStringLong(prototypeSaveScript);
    }

    public static StorageItemKey fromPacket(PacketReader reader) {
        return new StorageItemKey(
                reader.getNextString(),
                reader.getNextString(),
                reader.getNextString(),
                reader.getNextString(),
                reader.getNextStringLong()
        );
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StorageItemKey)) {
            return false;
        }
        StorageItemKey that = (StorageItemKey) other;
        return itemStringId.equals(that.itemStringId) && prototypeSaveScript.equals(that.prototypeSaveScript);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemStringId, prototypeSaveScript);
    }
}
