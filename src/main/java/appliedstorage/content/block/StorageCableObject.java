package appliedstorage.content.block;

import java.awt.Color;

public class StorageCableObject extends TexturedDisplayObject {
    public StorageCableObject() {
        super("storagecable", new Color(105, 170, 196), 16);
        this.stackSize = 999;
    }
}
