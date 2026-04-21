package appliedstorage.content.item;

import appliedstorage.core.storage.StorageDiskState;
import appliedstorage.core.storage.StorageDiskTier;
import necesse.engine.util.GameBlackboard;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.save.LoadData;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.Item;
import necesse.inventory.item.matItem.MatItem;

public class StorageDiskItem extends MatItem {
    private static final String STATE_DATA_KEY = "appliedstorage_disk_state";
    private final StorageDiskTier tier;
    private final int distinctTypeCapacity;

    public StorageDiskItem(StorageDiskTier tier, int distinctTypeCapacity) {
        super(1, Item.Rarity.NORMAL, "material");
        this.tier = tier;
        this.distinctTypeCapacity = distinctTypeCapacity;
    }

    @Override
    public ListGameTooltips getTooltips(InventoryItem item, PlayerMob perspective, GameBlackboard blackboard) {
        ListGameTooltips tooltips = super.getTooltips(item, perspective, blackboard);
        tooltips.add("Distinct item types: " + distinctTypeCapacity);
        tooltips.add("Per-type cap: " + tier.getPerTypeCapacityLabel());
        StorageDiskState state = readStoredState(item);
        long storedItems = state == null ? 0L : state.getTotalItemCount();
        int storedTypes = state == null ? 0 : state.getDistinctItemCount();
        tooltips.add("Stored: " + storedItems + " items / " + storedTypes + " types");
        return tooltips;
    }

    public StorageDiskTier getTier() {
        return tier;
    }

    public int getDistinctTypeCapacity() {
        return distinctTypeCapacity;
    }

    public StorageDiskState readStoredState(InventoryItem item) {
        if (item == null) {
            return null;
        }

        String script = item.getGndData().getString(STATE_DATA_KEY, "");
        if (script == null || script.isEmpty()) {
            return null;
        }

        try {
            StorageDiskState state = StorageDiskState.fromLoadData(new LoadData(script));
            return isCompatibleState(state) ? state : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    public void writeStoredState(InventoryItem item, StorageDiskState state) {
        if (item == null) {
            return;
        }

        GNDItemMap gndData = item.getGndData();
        if (state == null || state.isEmpty()) {
            gndData.clearItem(STATE_DATA_KEY);
        } else {
            gndData.setString(STATE_DATA_KEY, state.getSaveData("DISK_STATE").getScript());
        }
        item.setGndData(gndData);
    }

    private boolean isCompatibleState(StorageDiskState state) {
        return state != null
                && state.getTier() == tier
                && state.getDistinctTypeCapacity() == distinctTypeCapacity;
    }
}
