package appliedstorage.core.network;

import appliedstorage.content.entity.StorageBayObjectEntity;
import appliedstorage.core.index.AggregateStorageIndex;
import appliedstorage.core.model.StorageEntry;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.query.StorageQuery;
import appliedstorage.core.query.StorageQueryPage;
import necesse.engine.registries.RecipeTechRegistry;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.InventoryItem;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.RecipeCraftedEvent;
import necesse.level.gameObject.container.CraftingStationObject;
import necesse.level.maps.Level;

import java.awt.Point;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public final class StorageNetworkService {
    private final Level level;
    private final Point origin;

    public StorageNetworkService(Level level, int originTileX, int originTileY) {
        this.level = level;
        this.origin = new Point(originTileX, originTileY);
    }

    public StorageNetworkSnapshot snapshot() {
        return StorageNetworkScanner.scan(level, origin.x, origin.y);
    }

    public StorageQueryPage query(StorageQuery query) {
        return snapshot().getIndex().query(query);
    }

    public long insertItem(InventoryItem item) {
        long remaining = item.getAmount();
        StorageNetworkSnapshot snapshot = snapshot();
        for (Point bayTile : snapshot.getBayTiles()) {
            if (remaining <= 0L) {
                break;
            }
            StorageBayObjectEntity bay = level.entityManager.getObjectEntity(bayTile.x, bayTile.y, StorageBayObjectEntity.class);
            if (bay != null) {
                remaining = bay.insertItem(item, remaining);
            }
        }
        return remaining;
    }

    public InventoryItem extractItem(StorageItemKey key, int amount) {
        if (amount <= 0) {
            return null;
        }

        int remaining = amount;
        int extracted = 0;
        StorageNetworkSnapshot snapshot = snapshot();
        for (Point bayTile : snapshot.getBayTiles()) {
            if (remaining <= 0) {
                break;
            }
            StorageBayObjectEntity bay = level.entityManager.getObjectEntity(bayTile.x, bayTile.y, StorageBayObjectEntity.class);
            if (bay != null) {
                int taken = bay.extractItem(key, remaining);
                extracted += taken;
                remaining -= taken;
            }
        }
        return extracted > 0 ? key.toInventoryItem(extracted) : null;
    }

    public StorageEntry getFirstEntryByName(String searchTerm) {
        AggregateStorageIndex index = snapshot().getIndex();
        for (StorageEntry entry : index.snapshotEntries()) {
            if (entry.getKey().getNormalizedDisplayName().contains(searchTerm.toLowerCase())) {
                return entry;
            }
        }
        return null;
    }

    public Set<String> getAvailableCraftingTechs() {
        LinkedHashSet<String> techIds = new LinkedHashSet<String>();
        techIds.add(RecipeTechRegistry.NONE.getStringID());

        StorageNetworkSnapshot snapshot = snapshot();
        for (Point workstationTile : snapshot.getWorkstationTiles()) {
            if (level.getObject(workstationTile.x, workstationTile.y) instanceof CraftingStationObject) {
                CraftingStationObject station = (CraftingStationObject)level.getObject(workstationTile.x, workstationTile.y);
                for (necesse.inventory.recipe.Tech tech : station.getCraftingTechs()) {
                    techIds.add(tech.getStringID());
                }
            }
        }
        return techIds;
    }

    public int getConnectedWorkstationCount() {
        return snapshot().getWorkstationTiles().size();
    }

    public boolean canCraftRecipe(Recipe recipe, int amount) {
        if (recipe == null || amount <= 0 || !canUseRecipe(recipe)) {
            return false;
        }

        AggregateStorageIndex index = snapshot().getIndex();
        for (Ingredient ingredient : recipe.ingredients) {
            long have = 0L;
            long need = (long)ingredient.getIngredientAmount() * (long)amount;
            for (StorageEntry entry : index.snapshotEntries()) {
                if (ingredient.matchesItem(entry.getKey().toInventoryItem(1).item)) {
                    have += entry.getTotalCount();
                    if (have >= need) {
                        break;
                    }
                }
            }
            if (have < need) {
                return false;
            }
        }
        return true;
    }

    public int craftRecipe(ServerClient serverClient, Recipe recipe, int amount) {
        if (serverClient == null || recipe == null || amount <= 0) {
            return 0;
        }

        int crafted = 0;
        for (int i = 0; i < amount; i++) {
            if (!canCraftRecipe(recipe, 1)) {
                break;
            }

            for (Ingredient ingredient : recipe.ingredients) {
                removeIngredient(ingredient, ingredient.getIngredientAmount());
            }

            InventoryItem resultItem = recipe.resultItem.copy(recipe.resultAmount);
            serverClient.playerMob.getInv().addItemsDropRemaining(resultItem.copy(), "addback", serverClient.playerMob, true, true);
            RecipeCraftedEvent craftedEvent = new RecipeCraftedEvent(recipe, new ArrayList<necesse.inventory.InventoryItemsRemoved>());
            craftedEvent.resultItem = resultItem;
            recipe.submitCraftedEvent(craftedEvent);
            crafted++;
        }
        return crafted;
    }

    private boolean canUseRecipe(Recipe recipe) {
        return recipe.tech == null || getAvailableCraftingTechs().contains(recipe.tech.getStringID());
    }

    private void removeIngredient(Ingredient ingredient, int amount) {
        int remaining = amount;
        StorageNetworkSnapshot snapshot = snapshot();
        for (StorageEntry entry : snapshot.getIndex().snapshotEntries()) {
            if (remaining <= 0) {
                break;
            }
            if (!ingredient.matchesItem(entry.getKey().toInventoryItem(1).item)) {
                continue;
            }
            InventoryItem extracted = extractItem(entry.getKey(), remaining);
            if (extracted != null) {
                remaining -= extracted.getAmount();
            }
        }
    }
}
