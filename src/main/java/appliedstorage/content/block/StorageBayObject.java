package appliedstorage.content.block;

import appliedstorage.content.entity.StorageBayObjectEntity;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.inventory.item.toolItem.ToolType;
import necesse.level.gameObject.container.InventoryObject;
import necesse.level.maps.Level;

import java.awt.Color;
import java.awt.Rectangle;

public class StorageBayObject extends InventoryObject {
    public StorageBayObject() {
        super("storagebay", 8, new Rectangle(2, 2, 28, 28), ToolType.ALL, new Color(178, 136, 82));
        this.stackSize = 999;
        this.objectHealth = 50;
        this.isLightTransparent = true;
    }

    @Override
    public ObjectEntity getNewObjectEntity(Level level, int x, int y) {
        return new StorageBayObjectEntity(level, x, y);
    }
}
