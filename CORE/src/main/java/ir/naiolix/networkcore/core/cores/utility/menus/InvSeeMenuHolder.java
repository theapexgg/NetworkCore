package ir.naiolix.networkcore.core.cores.utility.menus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class InvSeeMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private final UUID targetId;
    private Inventory inventory;

    public InvSeeMenuHolder(UUID viewerId, UUID targetId) {
        this.viewerId = viewerId;
        this.targetId = targetId;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public UUID targetId() {
        return this.targetId;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }
}
