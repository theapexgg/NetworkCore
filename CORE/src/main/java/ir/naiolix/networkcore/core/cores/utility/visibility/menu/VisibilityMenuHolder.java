package ir.naiolix.networkcore.core.cores.utility.visibility.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class VisibilityMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private final VisibilityMenuType type;
    private Inventory inventory;

    public VisibilityMenuHolder(UUID viewerId, VisibilityMenuType type) {
        this.viewerId = viewerId;
        this.type = type;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public VisibilityMenuType type() {
        return this.type;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }
}
