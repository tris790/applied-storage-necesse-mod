package appliedstorage;

import appliedstorage.content.block.StorageCableObject;
import appliedstorage.content.block.StorageBayObject;
import appliedstorage.content.block.StorageTerminalObject;
import appliedstorage.content.container.StorageTerminalContainer;
import appliedstorage.content.container.events.StorageTerminalUpdateEvent;
import appliedstorage.content.item.StorageDiskItem;
import appliedstorage.core.storage.StorageDiskTier;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.registries.ObjectRegistry;
import necesse.engine.registries.RecipeTechRegistry;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;

@ModEntry
public class AppliedStorageMod {
    public static final String MOD_ID = "appliedstorage";
    public static final int DISTINCT_TYPES_PER_DISK = 64;
    public static int STORAGE_TERMINAL_CONTAINER;

    @SuppressWarnings("unused")
    private static final appliedstorage.core.index.AggregateStorageIndex BOOT_INDEX = new appliedstorage.core.index.AggregateStorageIndex();

    public void init() {
        ObjectRegistry.registerObject("storagecable", new StorageCableObject(), 5.0F, true);
        ObjectRegistry.registerObject("storagebay", new StorageBayObject(), 20.0F, true);
        ObjectRegistry.registerObject("storageterminal", new StorageTerminalObject(), 20.0F, true);
        STORAGE_TERMINAL_CONTAINER = ContainerRegistry.registerOEContainer(
                (client, uniqueSeed, objectEntity, reader) -> StorageTerminalContainer.openClient(client, uniqueSeed, objectEntity, reader),
                (serverClient, uniqueSeed, objectEntity, reader, serverObject) -> StorageTerminalContainer.openServer(serverClient, uniqueSeed, objectEntity, reader)
        );
        necesse.inventory.container.events.ContainerEventRegistry.registerUpdate(StorageTerminalUpdateEvent.class);

        ItemRegistry.registerItem("storagedisk1000", new StorageDiskItem(StorageDiskTier.TIER_1, DISTINCT_TYPES_PER_DISK), 10.0F, true);
        ItemRegistry.registerItem("storagedisk10000", new StorageDiskItem(StorageDiskTier.TIER_2, DISTINCT_TYPES_PER_DISK), 25.0F, true);
        ItemRegistry.registerItem("storagediskmax", new StorageDiskItem(StorageDiskTier.TIER_3, DISTINCT_TYPES_PER_DISK), 100.0F, true);
    }

    public void postInit() {
        registerTestingRecipe("storagecable");
        registerTestingRecipe("storagebay");
        registerTestingRecipe("storageterminal");
        registerTestingRecipe("storagedisk1000");
        registerTestingRecipe("storagedisk10000");
        registerTestingRecipe("storagediskmax");
    }

    private static void registerTestingRecipe(String resultItemId) {
        Recipes.registerModRecipe(new Recipe(
                resultItemId,
                1,
                RecipeTechRegistry.NONE,
                new Ingredient[]{
                        new Ingredient("oaklog", 1)
                }
        ));
    }
}
