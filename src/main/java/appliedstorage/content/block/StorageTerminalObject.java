package appliedstorage.content.block;

import appliedstorage.AppliedStorageMod;
import appliedstorage.content.container.StorageTerminalContainer;
import appliedstorage.content.entity.StorageTerminalObjectEntity;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.level.maps.Level;

import java.awt.Color;

public class StorageTerminalObject extends TexturedDisplayObject {
    public StorageTerminalObject() {
        super("storageterminal", new Color(110, 195, 132), 20);
        this.stackSize = 999;
    }

    @Override
    public ObjectEntity getNewObjectEntity(Level level, int x, int y) {
        return new StorageTerminalObjectEntity(level, x, y);
    }

    @Override
    public String getInteractTip(Level level, int x, int y, PlayerMob player, boolean debug) {
        return "Open terminal";
    }

    @Override
    public boolean canInteract(Level level, int x, int y, PlayerMob player) {
        return true;
    }

    @Override
    public void interact(Level level, int x, int y, PlayerMob player) {
        super.interact(level, x, y, player);
        if (level.isServer()) {
            StorageTerminalObjectEntity terminal = level.entityManager.getObjectEntity(x, y, StorageTerminalObjectEntity.class);
            if (terminal != null) {
                StorageTerminalContainer.openAndSendContainer(AppliedStorageMod.STORAGE_TERMINAL_CONTAINER, player.getServerClient(), terminal);
            }
        }
    }
}
