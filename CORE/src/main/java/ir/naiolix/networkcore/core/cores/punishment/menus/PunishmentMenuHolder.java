package ir.naiolix.networkcore.core.cores.punishment.menus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class PunishmentMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private final PunishmentMenuType type;
    private Inventory inventory;

    public PunishmentMenuHolder(UUID viewerId, PunishmentMenuType type) {
        this.viewerId = viewerId;
        this.type = type;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public PunishmentMenuType type() {
        return this.type;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        if (this.inventory == null) {
            throw new IllegalStateException("Menu inventory has not been assigned.");
        }

        return this.inventory;
    }
}
