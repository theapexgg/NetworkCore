package ir.naiolix.networkcore.core.cores.mod.service;

import ir.naiolix.networkcore.util.compat.InventoryCompat;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.model.StaffModeSnapshot;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class StaffModeService {

    private final Supplier<ModSettings> settings;
    private final StaffModeItemService itemService;
    private final ModMessageService messages;
    private final Map<UUID, StaffModeSnapshot> snapshots;

    public StaffModeService(
        Supplier<ModSettings> settings,
        StaffModeItemService itemService,
        ModMessageService messages
    ) {
        this.settings = settings;
        this.itemService = itemService;
        this.messages = messages;
        this.snapshots = new ConcurrentHashMap<>();
    }

    public void toggle(Player player) {
        if (active(player.getUniqueId())) {
            disable(player, true);
            return;
        }

        enable(player);
    }

    public void enable(Player player) {
        UUID playerId = player.getUniqueId();

        if (active(playerId)) {
            return;
        }

        this.snapshots.put(playerId, StaffModeSnapshot.capture(player));
        prepareInventory(player);
        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlight(true);
        this.messages.send(player, this.settings.get().messages().modEnabled());
    }

    public void disable(Player player, boolean notify) {
        StaffModeSnapshot snapshot = this.snapshots.remove(player.getUniqueId());

        if (snapshot == null) {
            if (notify) {
                this.messages.send(player, this.settings.get().messages().modAlreadyDisabled());
            }

            return;
        }

        snapshot.restore(player);

        if (notify) {
            this.messages.send(player, this.settings.get().messages().modDisabled());
        }
    }

    public boolean active(UUID playerId) {
        return this.snapshots.containsKey(playerId);
    }

    public void restoreOnQuit(Player player) {
        if (!this.settings.get().policy().restoreOnQuit()) {
            this.snapshots.remove(player.getUniqueId());
            return;
        }

        disable(player, false);
    }

    public void shutdown() {
        this.snapshots.clear();
    }

    private void prepareInventory(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(new ItemStack[4]);
        InventoryCompat.extraContents(inventory, new ItemStack[InventoryCompat.extraContents(inventory).length]);

        this.itemService.hotbarItems().forEach(inventory::setItem);
        player.updateInventory();
    }
}
