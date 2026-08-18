package ir.naiolix.networkcore.core.cores.mod.model;

import ir.naiolix.networkcore.util.compat.InventoryCompat;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public record StaffModeSnapshot(
    ItemStack[] storageContents,
    ItemStack[] armorContents,
    ItemStack[] extraContents,
    GameMode gameMode,
    boolean allowFlight,
    boolean flying
) {

    public static StaffModeSnapshot capture(Player player) {
        return new StaffModeSnapshot(
            cloneItems(InventoryCompat.storageContents(player.getInventory())),
            cloneItems(player.getInventory().getArmorContents()),
            cloneItems(InventoryCompat.extraContents(player.getInventory())),
            player.getGameMode(),
            player.getAllowFlight(),
            player.isFlying()
        );
    }

    public void restore(Player player) {
        InventoryCompat.storageContents(player.getInventory(), cloneItems(this.storageContents));
        player.getInventory().setArmorContents(cloneItems(this.armorContents));
        InventoryCompat.extraContents(player.getInventory(), cloneItems(this.extraContents));
        player.setGameMode(this.gameMode);
        player.setAllowFlight(this.allowFlight);
        player.setFlying(this.flying && this.allowFlight);
        player.updateInventory();
    }

    private static ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] clones = new ItemStack[items.length];

        for (int index = 0; index < items.length; index++) {
            ItemStack item = items[index];
            clones[index] = item == null ? null : item.clone();
        }

        return clones;
    }
}
