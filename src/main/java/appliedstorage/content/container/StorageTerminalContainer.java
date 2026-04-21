package appliedstorage.content.container;

import appliedstorage.content.container.events.StorageTerminalUpdateEvent;
import appliedstorage.content.entity.StorageTerminalObjectEntity;
import appliedstorage.core.index.AggregateStorageIndex;
import appliedstorage.core.model.StorageEntry;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.network.StorageNetworkSnapshot;
import appliedstorage.core.network.StorageNetworkService;
import appliedstorage.core.query.StorageQuery;
import appliedstorage.core.query.StorageQueryPage;
import appliedstorage.core.query.StorageSortMode;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.util.GameRandom;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.inventory.InventoryItem;
import necesse.inventory.PlayerInventoryManager;
import necesse.inventory.PlayerInventorySlot;
import necesse.inventory.container.Container;
import necesse.inventory.container.customAction.ContentCustomAction;
import necesse.inventory.container.customAction.EmptyCustomAction;
import necesse.inventory.item.Item;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class StorageTerminalContainer extends Container {
    public static final int PAGE_SIZE = 4096;

    private final StorageTerminalObjectEntity terminal;
    private StorageQuery currentQuery;
    private List<StorageEntry> currentEntries;
    private int totalResults;
    private int distinctEntries;
    private long totalItems;
    private int connectedWorkstations;
    private List<String> availableCategories;
    private List<String> availableCraftingTechs;

    public final ContentCustomAction runQueryAction;
    public final ContentCustomAction extractAction;
    public final ContentCustomAction pickupAction;
    public final ContentCustomAction fillSelectedSlotAction;
    public final ContentCustomAction craftRecipeAction;
    public final EmptyCustomAction depositDraggingAction;
    public final EmptyCustomAction depositSelectedAction;
    public final EmptyCustomAction depositInventoryAction;
    public final EmptyCustomAction debugFillAction;
    public final EmptyCustomAction refreshAction;

    public StorageTerminalContainer(NetworkClient client, int uniqueSeed, StorageTerminalObjectEntity terminal) {
        super(client, uniqueSeed);
        this.terminal = terminal;
        this.currentQuery = new StorageQuery("", "", StorageSortMode.NAME_ASC, 0, PAGE_SIZE);
        this.currentEntries = Collections.emptyList();
        this.availableCategories = Collections.emptyList();
        this.availableCraftingTechs = Collections.emptyList();

        this.runQueryAction = registerAction(new ContentCustomAction() {
            @Override
            protected void run(Packet packet) {
                setQuery(StorageQuery.fromPacket(new PacketReader(packet)), true);
            }
        });
        this.extractAction = registerAction(new ContentCustomAction() {
            @Override
            protected void run(Packet packet) {
                extractToPlayer(StorageItemKey.fromPacket(new PacketReader(packet)));
            }
        });
        this.pickupAction = registerAction(new ContentCustomAction() {
            @Override
            protected void run(Packet packet) {
                pickupToDragging(StorageItemKey.fromPacket(new PacketReader(packet)));
            }
        });
        this.fillSelectedSlotAction = registerAction(new ContentCustomAction() {
            @Override
            protected void run(Packet packet) {
                fillSelectedSlot(StorageItemKey.fromPacket(new PacketReader(packet)));
            }
        });
        this.craftRecipeAction = registerAction(new ContentCustomAction() {
            @Override
            protected void run(Packet packet) {
                PacketReader reader = new PacketReader(packet);
                craftRecipe(reader.getNextInt(), reader.getNextInt());
            }
        });
        this.depositDraggingAction = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                depositDraggingItem();
            }
        });
        this.depositSelectedAction = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                depositSelectedStack();
            }
        });
        this.depositInventoryAction = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                depositInventory();
            }
        });
        this.debugFillAction = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                debugFillStorage();
            }
        });
        this.refreshAction = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                setQuery(currentQuery, true);
            }
        });

        onEvent(StorageTerminalUpdateEvent.class, this::applyUpdate);
        if (client.isServer()) {
            setQuery(currentQuery, true);
        }
    }

    public static StorageTerminalContainer openServer(ServerClient serverClient, int uniqueSeed, necesse.entity.objectEntity.ObjectEntity objectEntity, Packet content) {
        return new StorageTerminalContainer(serverClient, uniqueSeed, (StorageTerminalObjectEntity)objectEntity);
    }

    public static StorageTerminalContainerForm openClient(Client client, int uniqueSeed, necesse.entity.objectEntity.ObjectEntity objectEntity, Packet content) {
        StorageTerminalContainer container = new StorageTerminalContainer(client.getClient(), uniqueSeed, (StorageTerminalObjectEntity)objectEntity);
        return new StorageTerminalContainerForm(client, container);
    }

    public static void openAndSendContainer(int containerId, ServerClient serverClient, StorageTerminalObjectEntity terminal) {
        ContainerRegistry.openAndSendContainer(serverClient, PacketOpenContainer.ObjectEntity(containerId, terminal));
    }

    public StorageQuery getCurrentQuery() {
        return currentQuery;
    }

    public List<StorageEntry> getCurrentEntries() {
        return currentEntries;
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

    public void requestQuery(StorageQuery query) {
        Packet packet = new Packet();
        query.write(new PacketWriter(packet));
        runQueryAction.runAndSend(packet);
    }

    public void requestExtract(StorageItemKey key) {
        Packet packet = new Packet();
        key.write(new PacketWriter(packet));
        extractAction.runAndSend(packet);
    }

    public void requestFillSelectedSlot(StorageItemKey key) {
        Packet packet = new Packet();
        key.write(new PacketWriter(packet));
        fillSelectedSlotAction.runAndSend(packet);
    }

    public void requestPickup(StorageItemKey key) {
        Packet packet = new Packet();
        key.write(new PacketWriter(packet));
        pickupAction.runAndSend(packet);
    }

    public void requestCraftRecipe(int recipeHash, int amount) {
        Packet packet = new Packet();
        PacketWriter writer = new PacketWriter(packet);
        writer.putNextInt(recipeHash);
        writer.putNextInt(amount);
        craftRecipeAction.runAndSend(packet);
    }

    public void requestDepositDragging() {
        depositDraggingAction.runAndSend();
    }

    public void depositSelected() {
        depositSelectedAction.runAndSend();
    }

    public void requestDepositInventory() {
        depositInventoryAction.runAndSend();
    }

    public void requestDebugFill() {
        debugFillAction.runAndSend();
    }

    public void refresh() {
        refreshAction.runAndSend();
    }

    @Override
    public boolean isValid(ServerClient serverClient) {
        return !terminal.removed() && serverClient.getLevel() == terminal.getLevel()
                && terminal.getLevel().getObject(terminal.tileX, terminal.tileY).isInInteractRange(terminal.getLevel(), terminal.tileX, terminal.tileY, serverClient.playerMob);
    }

    private void setQuery(StorageQuery query, boolean sendUpdate) {
        StorageQuery normalizedQuery = new StorageQuery(
                query.getSearchTerm(),
                query.getCategoryFilter(),
                query.getSortMode(),
                query.getOffset(),
                query.getLimit()
        );
        StorageNetworkService service = new StorageNetworkService(terminal.getLevel(), terminal.tileX, terminal.tileY);
        StorageNetworkSnapshot snapshot = service.snapshot();
        AggregateStorageIndex index = snapshot.getIndex();
        StorageQueryPage page = index.query(normalizedQuery);

        this.currentQuery = normalizedQuery;
        this.currentEntries = page.getEntries();
        this.totalResults = page.getTotalResults();
        this.distinctEntries = index.getDistinctEntryCount();
        this.totalItems = index.getTotalItemCount();
        this.connectedWorkstations = service.getConnectedWorkstationCount();
        this.availableCategories = collectCategories(index, normalizedQuery);
        this.availableCraftingTechs = new ArrayList<String>(service.getAvailableCraftingTechs());

        if (sendUpdate && client.isServer()) {
            new StorageTerminalUpdateEvent(currentQuery, currentEntries, totalResults, distinctEntries, totalItems, connectedWorkstations, availableCategories, availableCraftingTechs)
                    .applyAndSendToClient((ServerClient)client);
        }
    }

    private void applyUpdate(StorageTerminalUpdateEvent event) {
        this.currentQuery = event.getQuery();
        this.currentEntries = event.getEntries();
        this.totalResults = event.getTotalResults();
        this.distinctEntries = event.getDistinctEntries();
        this.totalItems = event.getTotalItems();
        this.connectedWorkstations = event.getConnectedWorkstations();
        this.availableCategories = event.getAvailableCategories();
        this.availableCraftingTechs = event.getAvailableCraftingTechs();
    }

    private void depositSelectedStack() {
        if (!client.isServer()) {
            return;
        }

        ServerClient serverClient = (ServerClient)client;
        PlayerInventoryManager inventoryManager = serverClient.playerMob.getInv();
        PlayerInventorySlot selectedSlot = serverClient.playerMob.getSelectedItemSlot();
        InventoryItem selectedItem = selectedSlot.getItem(inventoryManager);
        if (selectedItem == null || isSlotLocked(selectedSlot, inventoryManager) || selectedItem.isLocked()) {
            return;
        }

        InventoryItem workingCopy = selectedItem.copy();
        long remaining = terminal.insertItem(workingCopy);
        int inserted = (int)Math.max(0L, (long)selectedItem.getAmount() - remaining);
        if (inserted <= 0) {
            return;
        }

        if (inserted >= selectedItem.getAmount()) {
            selectedSlot.setItem(inventoryManager, null);
        } else {
            InventoryItem next = selectedItem.copy();
            next.setAmount(selectedItem.getAmount() - inserted);
            selectedSlot.setItem(inventoryManager, next);
        }
        setQuery(currentQuery, true);
    }

    private void depositInventory() {
        if (!client.isServer()) {
            return;
        }

        ServerClient serverClient = (ServerClient)client;
        PlayerInventoryManager inventoryManager = serverClient.playerMob.getInv();
        for (int slot = 0; slot < inventoryManager.main.getSize(); slot++) {
            PlayerInventorySlot playerSlot = new PlayerInventorySlot(inventoryManager.main, slot);
            if (isSlotLocked(playerSlot, inventoryManager)) {
                continue;
            }

            InventoryItem item = inventoryManager.main.getItem(slot);
            if (item == null || item.isLocked()) {
                continue;
            }

            InventoryItem workingCopy = item.copy();
            long remaining = terminal.insertItem(workingCopy);
            int inserted = (int)Math.max(0L, (long)item.getAmount() - remaining);
            if (inserted <= 0) {
                continue;
            }

            if (inserted >= item.getAmount()) {
                inventoryManager.main.clearSlot(slot);
            } else {
                InventoryItem next = item.copy();
                next.setAmount(item.getAmount() - inserted);
                inventoryManager.main.setItem(slot, next);
            }
        }
        setQuery(currentQuery, true);
    }

    private void extractToPlayer(StorageItemKey key) {
        if (!client.isServer()) {
            return;
        }

        ServerClient serverClient = (ServerClient)client;
        InventoryItem prototype = key.toInventoryItem(1);
        InventoryItem extracted = terminal.extractItem(key, prototype.itemStackSize());
        if (extracted == null) {
            return;
        }

        serverClient.playerMob.getInv().addItemsDropRemaining(extracted, "addback", serverClient.playerMob, true, true);
        setQuery(currentQuery, true);
    }

    private void pickupToDragging(StorageItemKey key) {
        if (!client.isServer()) {
            return;
        }

        InventoryItem prototype = key.toInventoryItem(1);
        if (prototype == null) {
            return;
        }

        InventoryItem draggingItem = getSlot(CLIENT_DRAGGING_SLOT).getItem();
        int targetAmount = prototype.itemStackSize();
        if (draggingItem != null) {
            StorageItemKey draggingKey = StorageItemKey.fromInventoryItem(draggingItem);
            if (!draggingKey.equals(key)) {
                return;
            }
            targetAmount = draggingItem.itemStackSize() - draggingItem.getAmount();
        }

        if (targetAmount <= 0) {
            return;
        }

        InventoryItem extracted = terminal.extractItem(key, targetAmount);
        if (extracted == null) {
            return;
        }

        if (draggingItem == null) {
            getSlot(CLIENT_DRAGGING_SLOT).setItem(extracted);
        } else {
            draggingItem.setAmount(draggingItem.getAmount() + extracted.getAmount());
            getSlot(CLIENT_DRAGGING_SLOT).setItem(draggingItem);
        }
        setQuery(currentQuery, true);
    }

    private void depositDraggingItem() {
        if (!client.isServer()) {
            return;
        }

        InventoryItem draggingItem = getSlot(CLIENT_DRAGGING_SLOT).getItem();
        if (draggingItem == null || draggingItem.isLocked() || getSlot(CLIENT_DRAGGING_SLOT).isItemLocked()) {
            return;
        }

        InventoryItem workingCopy = draggingItem.copy();
        long remaining = terminal.insertItem(workingCopy);
        int inserted = (int)Math.max(0L, (long)draggingItem.getAmount() - remaining);
        if (inserted <= 0) {
            return;
        }

        if (inserted >= draggingItem.getAmount()) {
            getSlot(CLIENT_DRAGGING_SLOT).setItem(null);
        } else {
            InventoryItem next = draggingItem.copy();
            next.setAmount(draggingItem.getAmount() - inserted);
            getSlot(CLIENT_DRAGGING_SLOT).setItem(next);
        }
        setQuery(currentQuery, true);
    }

    private void fillSelectedSlot(StorageItemKey key) {
        if (!client.isServer()) {
            return;
        }

        ServerClient serverClient = (ServerClient)client;
        PlayerInventoryManager inventoryManager = serverClient.playerMob.getInv();
        PlayerInventorySlot selectedSlot = serverClient.playerMob.getSelectedItemSlot();
        InventoryItem currentItem = selectedSlot.getItem(inventoryManager);

        int targetAmount = key.toInventoryItem(1).itemStackSize();
        if (currentItem != null) {
            StorageItemKey currentKey = StorageItemKey.fromInventoryItem(currentItem);
            if (!currentKey.equals(key)) {
                return;
            }
            targetAmount = currentItem.itemStackSize() - currentItem.getAmount();
        }

        if (targetAmount <= 0) {
            return;
        }

        InventoryItem extracted = terminal.extractItem(key, targetAmount);
        if (extracted == null) {
            return;
        }

        if (currentItem == null) {
            selectedSlot.setItem(inventoryManager, extracted);
        } else {
            currentItem.setAmount(currentItem.getAmount() + extracted.getAmount());
            selectedSlot.setItem(inventoryManager, currentItem);
        }
        setQuery(currentQuery, true);
    }

    private void debugFillStorage() {
        if (!client.isServer()) {
            return;
        }

        ServerClient serverClient = (ServerClient)client;
        GameRandom random = new GameRandom();
        ArrayList<Item> candidates = new ArrayList<Item>();
        for (Item item : ItemRegistry.getItems()) {
            if (item == null || !ItemRegistry.isObtainable(item.getID()) || !item.shouldShowInItemList()) {
                continue;
            }
            if (item instanceof appliedstorage.content.item.StorageDiskItem) {
                continue;
            }
            candidates.add(item);
        }

        if (candidates.isEmpty()) {
            return;
        }

        ArrayList<Item> shuffled = new ArrayList<Item>(candidates);
        Collections.shuffle(shuffled, random);
        int targetDistinctItems = Math.min(shuffled.size(), 600);
        for (int i = 0; i < targetDistinctItems; i++) {
            Item item = shuffled.get(i);
            InventoryItem generated = item.getDefaultLootItem(random, 100);
            if (generated == null) {
                generated = item.getDefaultItem(serverClient.playerMob, 1);
            }
            if (generated == null) {
                continue;
            }

            int maxAmount = Math.max(1, Math.min(generated.itemStackSize(), 250));
            generated.setAmount(random.getIntBetween(1, maxAmount));
            terminal.insertItem(generated);
        }

        int extraStacks = Math.min(shuffled.size(), 200);
        for (int i = 0; i < extraStacks; i++) {
            Item item = shuffled.get(random.getIntBetween(0, shuffled.size() - 1));
            InventoryItem generated = item.getDefaultLootItem(random, 100);
            if (generated == null) {
                generated = item.getDefaultItem(serverClient.playerMob, 1);
            }
            if (generated == null) {
                continue;
            }

            int maxAmount = Math.max(1, Math.min(generated.itemStackSize(), 250));
            generated.setAmount(random.getIntBetween(1, maxAmount));
            terminal.insertItem(generated);
        }

        setQuery(currentQuery, true);
    }

    private void craftRecipe(int recipeHash, int amount) {
        if (!client.isServer() || amount <= 0) {
            return;
        }

        Recipe recipe = Recipes.getRecipeFromHash(recipeHash);
        if (recipe == null) {
            return;
        }

        StorageNetworkService service = new StorageNetworkService(terminal.getLevel(), terminal.tileX, terminal.tileY);
        if (service.craftRecipe((ServerClient)client, recipe, amount) > 0) {
            setQuery(currentQuery, true);
        }
    }

    private static List<String> collectCategories(AggregateStorageIndex index, StorageQuery query) {
        LinkedHashSet<String> categories = new LinkedHashSet<String>();
        for (StorageEntry entry : index.snapshotEntries()) {
            if (!query.getSearchTerm().isEmpty() && !entry.getKey().getNormalizedDisplayName().contains(query.getSearchTerm())) {
                continue;
            }
            categories.add(entry.getKey().getCategoryKey());
        }
        return new ArrayList<String>(categories);
    }

    private static boolean isSlotLocked(PlayerInventorySlot slot, PlayerInventoryManager inventoryManager) {
        return slot != null && slot.isItemLocked(inventoryManager);
    }
}
