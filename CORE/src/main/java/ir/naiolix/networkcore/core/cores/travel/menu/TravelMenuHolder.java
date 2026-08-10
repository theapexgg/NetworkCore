package ir.naiolix.networkcore.core.cores.travel.menu;

import ir.naiolix.networkcore.core.cores.travel.model.TravelMenuType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class TravelMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private final TravelMenuType type;
    private Inventory inventory;

    public TravelMenuHolder(UUID viewerId, TravelMenuType type) {
        this.viewerId = viewerId;
        this.type = type;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public TravelMenuType type() {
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
