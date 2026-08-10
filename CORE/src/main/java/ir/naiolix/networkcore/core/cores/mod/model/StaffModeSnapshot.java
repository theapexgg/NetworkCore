package ir.naiolix.networkcore.core.cores.mod.model;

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
            cloneItems(player.getInventory().getStorageContents()),
            cloneItems(player.getInventory().getArmorContents()),
            cloneItems(player.getInventory().getExtraContents()),
            player.getGameMode(),
            player.getAllowFlight(),
            player.isFlying()
        );
    }

    public void restore(Player player) {
        player.getInventory().setStorageContents(cloneItems(this.storageContents));
        player.getInventory().setArmorContents(cloneItems(this.armorContents));
        player.getInventory().setExtraContents(cloneItems(this.extraContents));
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
