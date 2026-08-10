package ir.naiolix.networkcore.core.cores.report.menus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class ReportMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private Inventory inventory;

    public ReportMenuHolder(UUID viewerId) {
        this.viewerId = viewerId;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }
}
