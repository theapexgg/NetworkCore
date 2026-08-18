package ir.naiolix.networkcore.core.cores.mod.listener;

import ir.naiolix.networkcore.util.compat.InventoryCompat;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.menus.ModTargetMenuHolder;
import ir.naiolix.networkcore.core.cores.mod.menus.ModTargetMenuService;
import ir.naiolix.networkcore.core.cores.mod.model.StaffModeAction;
import ir.naiolix.networkcore.core.cores.mod.service.FreezeService;
import ir.naiolix.networkcore.core.cores.mod.service.StaffModeItemService;
import ir.naiolix.networkcore.core.cores.mod.service.StaffModeService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class StaffModeListener implements Listener {

    private final Supplier<ModSettings> settings;
    private final StaffModeService staffMode;
    private final FreezeService freezeService;
    private final StaffModeItemService itemService;
    private final ModTargetMenuService targetMenu;
    private final ModMessageService messages;

    public StaffModeListener(
        Supplier<ModSettings> settings,
        StaffModeService staffMode,
        FreezeService freezeService,
        StaffModeItemService itemService,
        ModTargetMenuService targetMenu,
        ModMessageService messages
    ) {
        this.settings = settings;
        this.staffMode = staffMode;
        this.freezeService = freezeService;
        this.itemService = itemService;
        this.targetMenu = targetMenu;
        this.messages = messages;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.staffMode.restoreOnQuit(event.getPlayer());
        this.freezeService.unfreeze(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!this.freezeService.frozen(player.getUniqueId())) {
            return;
        }

        if (!changedBlock(event.getFrom(), event.getTo())) {
            return;
        }

        event.setCancelled(true);
        this.messages.send(player, this.settings.get().messages().frozenMove());
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!this.settings.get().policy().cancelDrops()) {
            return;
        }

        if (this.staffMode.active(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof ModTargetMenuHolder) {
            return;
        }

        if (!this.settings.get().policy().cancelInventoryClick()) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (this.staffMode.active(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!this.settings.get().policy().cancelDamage()) {
            return;
        }

        if (event.getEntity() instanceof Player player
            && this.staffMode.active(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamageByStaff(EntityDamageByEntityEvent event) {
        if (!this.settings.get().policy().cancelDamage()) {
            return;
        }

        if (event.getDamager() instanceof Player player
            && this.staffMode.active(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (!this.staffMode.active(player.getUniqueId())) {
            return;
        }

        Optional<StaffModeAction> action = this.itemService.action(event.getItem());

        if (action.isEmpty()) {
            return;
        }

        event.setCancelled(true);

        if (!rightClick(event.getAction())) {
            return;
        }

        if (action.get() == StaffModeAction.EXIT) {
            this.staffMode.disable(player, true);
            return;
        }

        this.targetMenu.open(player, action.get());
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractAtEntityEvent event) {
        Player staff = event.getPlayer();

        if (!this.staffMode.active(staff.getUniqueId())) {
            return;
        }

        if (!(event.getRightClicked() instanceof Player target)) {
            return;
        }

        ItemStack item = InventoryCompat.mainHand(staff.getInventory());
        Optional<StaffModeAction> action = this.itemService.action(item);

        if (action.isEmpty()) {
            return;
        }

        event.setCancelled(true);
        handlePlayerAction(staff, target, action.get());
    }

    private void handlePlayerAction(Player staff, Player target, StaffModeAction action) {
        switch (action) {
            case FREEZE -> toggleFreeze(staff, target);
            case INSPECT -> inspect(staff, target);
            case EXIT -> this.staffMode.disable(staff, true);
        }
    }

    private void toggleFreeze(Player staff, Player target) {
        boolean frozen = this.freezeService.toggle(target.getUniqueId());

        if (frozen) {
            this.messages.send(staff, this.settings.get().messages().targetFrozen(), Map.of(
                "player", target.getName()
            ));
            this.messages.send(target, this.settings.get().messages().frozen());
            return;
        }

        this.messages.send(staff, this.settings.get().messages().targetUnfrozen(), Map.of(
            "player", target.getName()
        ));
        this.messages.send(target, this.settings.get().messages().unfrozen());
    }

    private void inspect(Player staff, Player target) {
        staff.openInventory(target.getInventory());
        this.messages.send(staff, this.settings.get().messages().inspected(), Map.of(
            "player", target.getName()
        ));
    }

    private boolean rightClick(Action action) {
        return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
    }

    private boolean changedBlock(Location first, Location second) {
        if (second == null) {
            return false;
        }

        return first.getBlockX() != second.getBlockX()
            || first.getBlockY() != second.getBlockY()
            || first.getBlockZ() != second.getBlockZ();
    }
}
