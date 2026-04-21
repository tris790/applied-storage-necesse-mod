package appliedstorage.content.container;

import appliedstorage.core.model.StorageEntry;
import appliedstorage.core.model.StorageItemKey;
import appliedstorage.core.query.StorageQuery;
import appliedstorage.core.query.StorageSortMode;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.ComponentList;
import necesse.gfx.forms.ContainerComponent;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormBreakLine;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormDropdownSelectionButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormItemIcon;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.forms.components.lists.FormItemList;
import necesse.gfx.forms.presets.containerComponent.ContainerFormSwitcher;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.slots.ContainerSlot;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class StorageTerminalContainerForm extends ContainerFormSwitcher<StorageTerminalContainer> {
    private static final String ALL_CATEGORIES = "";
    private static final long SEARCH_DEBOUNCE_MS = 180L;
    private static final int FORM_WIDTH = 1040;
    private static final int FORM_HEIGHT = 700;
    private static final int FORM_TOP_MARGIN = 108;
    private static final int CONTENT_TOP = 148;
    private static final int CONTENT_BOTTOM_PADDING = 16;
    private static final int CONTENT_HEIGHT = FORM_HEIGHT - CONTENT_TOP - CONTENT_BOTTOM_PADDING;

    private final Form mainForm;
    private final FormTextInput searchInput;
    private final FormDropdownSelectionButton<StorageSortMode> sortSelect;
    private final FormDropdownSelectionButton<String> categorySelect;
    private final FormLabel summaryLabel;
    private final FormLabel selectedItemLabel;
    private final TerminalItemList resultsList;
    private final FormContentBox recipesBox;

    private StorageItemKey selectedKey;
    private boolean searchDebouncePending;
    private long searchDebounceDeadlineMs;
    private String lastCategorySignature;
    private int lastResultSignature;
    private int lastSelectionSignature;

    public StorageTerminalContainerForm(Client client, StorageTerminalContainer container) {
        super(client, container);

        this.mainForm = addComponent(new Form("storageterminal", FORM_WIDTH, FORM_HEIGHT));
        this.mainForm.setDraggingBox(new Rectangle(0, 0, FORM_WIDTH, 36));
        this.makeCurrent(mainForm);

        ComponentList<necesse.gfx.forms.components.FormComponent> components = mainForm.getComponentList();
        components.addComponent(new FormLabel("Applied Storage Terminal", new FontOptions(20), -1, 12, 10, FORM_WIDTH - 24));
        components.addComponent(new FormBreakLine(FormBreakLine.ALIGN_BEGINNING, 12, 36, FORM_WIDTH - 24, true));

        this.searchInput = components.addComponent(new FormTextInput(12, 48, FormInputSize.SIZE_32, 270, 128));
        this.searchInput.placeHolder = new StaticMessage("Search network");
        this.searchInput.onChange(event -> scheduleSearchDebounce());
        this.searchInput.onSubmit(event -> requestSearch());

        this.sortSelect = components.addComponent(new FormDropdownSelectionButton<StorageSortMode>(292, 52, FormInputSize.SIZE_24, ButtonColor.BASE, 160));
        this.sortSelect.options.add(StorageSortMode.NAME_ASC, new StaticMessage("Name A-Z"));
        this.sortSelect.options.add(StorageSortMode.NAME_DESC, new StaticMessage("Name Z-A"));
        this.sortSelect.options.add(StorageSortMode.QUANTITY_DESC, new StaticMessage("Count High-Low"));
        this.sortSelect.options.add(StorageSortMode.QUANTITY_ASC, new StaticMessage("Count Low-High"));
        this.sortSelect.options.add(StorageSortMode.CATEGORY_ASC, new StaticMessage("Category"));
        this.sortSelect.onSelected(event -> requestSearch());

        this.categorySelect = components.addComponent(new FormDropdownSelectionButton<String>(462, 52, FormInputSize.SIZE_24, ButtonColor.BASE, 180));
        this.categorySelect.onSelected(event -> requestSearch());

        components.addComponent(new FormContentIconButton(652, 48, FormInputSize.SIZE_32, ButtonColor.BASE, getInterfaceStyle().button_search_24,
                new StaticMessage("Search"))).onClicked(event -> requestSearch());
        components.addComponent(new FormContentIconButton(690, 48, FormInputSize.SIZE_32, ButtonColor.BASE, getInterfaceStyle().button_reset_20,
                new StaticMessage("Refresh storage"))).onClicked(event -> container.refresh());
        components.addComponent(new FormContentIconButton(728, 48, FormInputSize.SIZE_32, ButtonColor.BASE, getInterfaceStyle().inventory_quickstack_in,
                new StaticMessage("Deposit entire inventory"))).onClicked(event -> container.requestDepositInventory());
        components.addComponent(new FormContentIconButton(766, 48, FormInputSize.SIZE_32, ButtonColor.BASE, getInterfaceStyle().button_plus_20,
                new StaticMessage("Fill storage with random debug items"))).onClicked(event -> container.requestDebugFill());

        this.summaryLabel = components.addComponent(new FormLabel("", new FontOptions(16), -1, 12, 90, 700));
        this.selectedItemLabel = components.addComponent(new FormLabel("", new FontOptions(16), -1, 734, 90, 294));

        components.addComponent(new FormLabel("Storage", new FontOptions(18), -1, 12, 120, 220));
        components.addComponent(new FormLabel("Crafting", new FontOptions(18), -1, 734, 120, 220));

        this.resultsList = components.addComponent(new TerminalItemList(12, CONTENT_TOP, 704, CONTENT_HEIGHT));
        this.recipesBox = components.addComponent(new FormContentBox(734, CONTENT_TOP, 294, CONTENT_HEIGHT));
        this.recipesBox.alwaysShowVerticalScrollBar = true;

        syncInputsFromContainer();
        rebuildAll(true);
        updateFormPosition();
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob player, Rectangle rectangle) {
        flushDebouncedSearch();
        rebuildAll(false);
        super.draw(tickManager, player, rectangle);
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        updateFormPosition();
    }

    @Override
    public boolean shouldOpenInventory() {
        return true;
    }

    private void syncInputsFromContainer() {
        StorageQuery query = container.getCurrentQuery();
        searchInput.setText(query.getSearchTerm());
        sortSelect.setSelected(query.getSortMode(), new StaticMessage(getSortLabel(query.getSortMode())));
        lastCategorySignature = null;
        lastResultSignature = Integer.MIN_VALUE;
        lastSelectionSignature = Integer.MIN_VALUE;
    }

    private void rebuildAll(boolean force) {
        rebuildCategoryOptions();
        ensureSelectedKey();
        updateSummary();

        int resultSignature = buildResultSignature();
        if (force || resultSignature != lastResultSignature) {
            lastResultSignature = resultSignature;
            resultsList.refreshEntries(container.getCurrentEntries());
        }

        int selectionSignature = buildSelectionSignature();
        if (force || selectionSignature != lastSelectionSignature) {
            lastSelectionSignature = selectionSignature;
            rebuildRecipeList();
        }
    }

    private void rebuildCategoryOptions() {
        String signature = container.getAvailableCategories().toString() + "|" + container.getCurrentQuery().getCategoryFilter();
        if (signature.equals(lastCategorySignature)) {
            return;
        }

        String selectedCategory = container.getCurrentQuery().getCategoryFilter();
        categorySelect.options.clear();
        categorySelect.options.add(ALL_CATEGORIES, new StaticMessage("All categories"));
        for (String category : container.getAvailableCategories()) {
            categorySelect.options.add(category, new StaticMessage(category));
        }
        categorySelect.setSelected(selectedCategory, new StaticMessage(selectedCategory.isEmpty() ? "All categories" : selectedCategory));
        lastCategorySignature = signature;
    }

    private void ensureSelectedKey() {
        if (selectedKey != null && getSelectedEntry() != null) {
            return;
        }
        selectedKey = container.getCurrentEntries().isEmpty() ? null : container.getCurrentEntries().get(0).getKey();
    }

    private void updateSummary() {
        summaryLabel.setText("Types: " + container.getDistinctEntries() + "  Matching: " + container.getTotalResults() + "  Items: " + container.getTotalItems());
        if (selectedKey == null) {
            selectedItemLabel.setText("Selected: none");
            return;
        }

        StorageEntry selectedEntry = getSelectedEntry();
        if (selectedEntry != null) {
            selectedItemLabel.setText("Selected: " + selectedEntry.getKey().getDisplayName() + " x" + selectedEntry.getTotalCount());
        } else {
            selectedItemLabel.setText("Selected: " + selectedKey.getDisplayName());
        }
    }

    private void rebuildRecipeList() {
        ComponentList<necesse.gfx.forms.components.FormComponent> recipeComponents = recipesBox.getComponentList();
        recipeComponents.clearComponents();

        int y = 6;
        recipeComponents.addComponent(new FormLabel("Recipes", new FontOptions(16), -1, 6, y, 180));
        y += 28;

        if (selectedKey == null) {
            recipeComponents.addComponent(new FormLabel("Select a storage item to see matching recipes.", new FontOptions(14), -1, 6, y, 190));
            recipesBox.fitContentBoxToComponents();
            return;
        }

        List<Recipe> recipes = getRecipesForSelected();
        if (recipes.isEmpty()) {
            recipeComponents.addComponent(new FormLabel("No connected recipe produces this item.", new FontOptions(14), -1, 6, y, 190));
            recipesBox.fitContentBoxToComponents();
            return;
        }

        for (Recipe recipe : recipes) {
            InventoryItem result = recipe.resultItem.copy(recipe.resultAmount);
            recipeComponents.addComponent(new FormItemIcon(6, y, result, true));
            recipeComponents.addComponent(new FormLabel(result.getItemDisplayName() + " x" + result.getAmount(), new FontOptions(14), -1, 42, y + 7, 190));
            recipeComponents.addComponent(new FormContentIconButton(258, y, FormInputSize.SIZE_24, ButtonColor.BASE, getInterfaceStyle().button_plus_20,
                    new StaticMessage("Craft 1"))).onClicked(event -> container.requestCraftRecipe(recipe.getRecipeHash(), 1));
            y += 32;
        }

        recipesBox.fitContentBoxToComponents();
    }

    private List<Recipe> getRecipesForSelected() {
        ArrayList<Recipe> recipes = new ArrayList<Recipe>();
        if (selectedKey == null) {
            return recipes;
        }

        int itemId = selectedKey.toInventoryItem(1).item.getID();
        for (Recipe recipe : Recipes.getRecipesFromResult(itemId)) {
            if (recipe.tech == null || container.getAvailableCraftingTechs().contains(recipe.tech.getStringID())) {
                recipes.add(recipe);
            }
        }
        return recipes;
    }

    private void requestSearch() {
        searchDebouncePending = false;
        String searchTerm = searchInput.getText();
        String category = categorySelect.getSelected() == null ? ALL_CATEGORIES : categorySelect.getSelected();
        StorageSortMode sortMode = sortSelect.getSelected() == null ? StorageSortMode.NAME_ASC : sortSelect.getSelected();
        StorageQuery currentQuery = container.getCurrentQuery();
        if (currentQuery.getSearchTerm().equals(searchTerm)
                && currentQuery.getCategoryFilter().equals(category)
                && currentQuery.getSortMode() == sortMode
                && currentQuery.getOffset() == 0
                && currentQuery.getLimit() == StorageTerminalContainer.PAGE_SIZE) {
            return;
        }

        container.requestQuery(new StorageQuery(
                searchTerm,
                category,
                sortMode,
                0,
                StorageTerminalContainer.PAGE_SIZE
        ));
        selectedKey = null;
    }

    private void scheduleSearchDebounce() {
        searchDebouncePending = true;
        searchDebounceDeadlineMs = System.currentTimeMillis() + SEARCH_DEBOUNCE_MS;
    }

    private void flushDebouncedSearch() {
        if (searchDebouncePending && System.currentTimeMillis() >= searchDebounceDeadlineMs) {
            requestSearch();
        }
    }

    private StorageEntry getSelectedEntry() {
        if (selectedKey == null) {
            return null;
        }
        for (StorageEntry entry : container.getCurrentEntries()) {
            if (entry.getKey().equals(selectedKey)) {
                return entry;
            }
        }
        return null;
    }

    private void updateFormPosition() {
        GameWindow window = WindowManager.getWindow();
        if (window != null) {
            mainForm.setPosMiddle(window.getHudWidth() / 2, FORM_TOP_MARGIN + FORM_HEIGHT / 2);
        } else {
            ContainerComponent.setPosMiddle(mainForm);
        }
    }

    private boolean hasDraggingItem() {
        ContainerSlot draggingSlot = container.getSlot(container.CLIENT_DRAGGING_SLOT);
        return draggingSlot != null && !draggingSlot.isClear();
    }

    private int buildResultSignature() {
        int signature = container.getCurrentEntries().size();
        for (StorageEntry entry : container.getCurrentEntries()) {
            signature = signature * 31 + entry.getKey().hashCode();
            signature = signature * 31 + Long.hashCode(entry.getTotalCount());
        }
        signature = signature * 31 + container.getTotalResults();
        return signature;
    }

    private int buildSelectionSignature() {
        return selectedKey == null ? 0 : selectedKey.hashCode();
    }

    private static String getSortLabel(StorageSortMode mode) {
        switch (mode) {
            case NAME_DESC:
                return "Name Z-A";
            case QUANTITY_ASC:
                return "Count Low-High";
            case QUANTITY_DESC:
                return "Count High-Low";
            case CATEGORY_ASC:
                return "Category";
            case NAME_ASC:
            default:
                return "Name A-Z";
        }
    }

    private class TerminalItemList extends FormItemList {
        private TerminalItemList(int x, int y, int width, int height) {
            super(x, y, width, height, UpdateMode.WAIT_FULl);
            setSorted(false);
        }

        @Override
        public void addAllItems(List<InventoryItem> items) {
            for (StorageEntry entry : container.getCurrentEntries()) {
                int amount = (int)Math.min(Integer.MAX_VALUE, entry.getTotalCount());
                items.add(entry.getKey().toInventoryItem(amount));
            }
        }

        @Override
        public void onItemClicked(InventoryItem item, InputEvent event) {
            selectedKey = StorageItemKey.fromInventoryItem(item);
            if (hasDraggingItem()) {
                container.requestDepositDragging();
            } else {
                container.requestPickup(selectedKey);
            }
            lastSelectionSignature = Integer.MIN_VALUE;
            event.use();
        }

        @Override
        public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob player) {
            super.handleInputEvent(event, tickManager, player);
            if (!event.isUsed() && event.state && event.isMouseWheelEvent() && isMouseOverElementSpace(event)) {
                int direction = event.getMouseWheelY() > 0.0D ? -1 : (event.getMouseWheelY() < 0.0D ? 1 : 0);
                if (direction != 0 && scroll(direction * getScrollAmount())) {
                    event.use();
                }
            }
            if (!event.isUsed() && event.state && event.isMouseClickEvent() && isMouseOverElementSpace(event) && hasDraggingItem()) {
                container.requestDepositDragging();
                event.use();
            }
        }

        private void refreshEntries(List<StorageEntry> entries) {
            reset();
            addAllItems(allItems);
            updateList(true);
            if (selectedKey == null && !entries.isEmpty()) {
                selectedKey = entries.get(0).getKey();
            }
        }
    }
}
