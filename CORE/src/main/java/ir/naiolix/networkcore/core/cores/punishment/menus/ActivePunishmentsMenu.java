package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTarget;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import ir.naiolix.networkcore.core.cores.punishment.service.DurationFormatter;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import ir.naiolix.networkcore.util.compat.LegacyText;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ActivePunishmentsMenu implements Listener {

    private static final int[] LIST_SLOTS = PunishmentMenuLayout.LADDER_CONTENT_SLOTS;

    private final NetworkCorePlugin plugin;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;
    private final PunishmentServiceImpl service;
    private final PunishmentMenuItems items;
    private final PunishmentMenuActionService actions;
    private final Map<UUID, View> views;
    private final Set<UUID> ignoreClose;

    public ActivePunishmentsMenu(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        PunishmentMenuItems items,
        PunishmentMenuActionService actions
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.service = service;
        this.items = items;
        this.actions = actions;
        this.views = new ConcurrentHashMap<>();
        this.ignoreClose = ConcurrentHashMap.newKeySet();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void open(Player viewer, PunishmentType filter) {
        open(viewer, filter, 0);
    }

    public void open(Player viewer, PunishmentType filter, int page) {
        List<ActivePunishment> actives = this.service.cachedActives(filter);
        View view = new View(filter, page, actives, null);
        this.views.put(viewer.getUniqueId(), view);
        showList(viewer, view);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        View view = this.views.get(player.getUniqueId());
        if (view == null) {
            return;
        }

        if (holder.confirm()) {
            handleConfirm(player, view, event.getRawSlot());
            return;
        }

        handleList(player, view, event.getRawSlot());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        if (this.ignoreClose.contains(holder.viewerId())) {
            return;
        }
        if (holder.confirm()) {
            return;
        }
        this.views.remove(holder.viewerId());
    }

    private void handleList(Player player, View view, int slot) {
        if (slot == PunishmentMenuLayout.CLOSE_SLOT) {
            player.closeInventory();
            this.views.remove(player.getUniqueId());
            return;
        }
        if (slot == PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT && view.page > 0) {
            open(player, view.filter, view.page - 1);
            return;
        }
        int lastPage = lastPage(view.actives.size());
        if (slot == PunishmentMenuLayout.PUNISH_NEXT_SLOT && view.page < lastPage) {
            open(player, view.filter, view.page + 1);
            return;
        }

        ActivePunishment active = view.slots.get(slot);
        if (active == null) {
            return;
        }
        if (!canRevoke(player, active.type())) {
            this.messages.send(player, settings().messages().noPermission());
            return;
        }

        view.pending = active;
        showConfirm(player, view, active);
    }

    private void handleConfirm(Player player, View view, int slot) {
        ActivePunishment pending = view.pending;
        if (pending == null) {
            open(player, view.filter, view.page);
            return;
        }

        if (slot == PunishmentMenuLayout.CONFIRM_CANCEL_SLOT) {
            view.pending = null;
            showList(player, view);
            return;
        }

        boolean falseRevoke = slot == PunishmentMenuLayout.CONFIRM_FALSE_REVOKE_SLOT;
        boolean revoke = slot == PunishmentMenuLayout.CONFIRM_REVOKE_SLOT || falseRevoke;
        if (!revoke) {
            return;
        }
        if (!canRevoke(player, pending.type())) {
            this.messages.send(player, settings().messages().noPermission());
            return;
        }

        this.actions.revoke(
            player,
            targetOf(pending),
            pending.type(),
            !falseRevoke,
            () -> open(player, view.filter, view.page)
        );
    }

    private void showList(Player player, View view) {
        String filterLabel = view.filter == null ? "ALL" : view.filter.name();
        Holder holder = new Holder(player.getUniqueId(), false);
        Inventory inventory = Bukkit.createInventory(
            holder,
            PunishmentMenuLayout.PUNISH_SIZE,
            LegacyText.inventoryTitle("<dark_gray>Active: <white>" + filterLabel + "</white>")
        );
        holder.inventory(inventory);
        this.items.renderFrame(inventory);

        int perPage = LIST_SLOTS.length;
        int start = view.page * perPage;
        view.slots.clear();

        if (view.actives.isEmpty()) {
            inventory.setItem(22, ItemBuilder.of("GRAY_DYE")
                .name("<gray>No active punishments</gray>")
                .lore("<gray>Nobody is banned, muted, or blacklisted.</gray>")
                .build());
        } else {
            for (int i = 0; i < perPage && start + i < view.actives.size(); i++) {
                ActivePunishment active = view.actives.get(start + i);
                int slot = LIST_SLOTS[i];
                view.slots.put(slot, active);
                inventory.setItem(slot, listItem(active, canRevoke(player, active.type())));
            }
        }

        if (view.page > 0) {
            inventory.setItem(
                PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT,
                this.items.previousItem(view.page)
            );
        }
        int last = lastPage(view.actives.size());
        if (view.page < last) {
            inventory.setItem(
                PunishmentMenuLayout.PUNISH_NEXT_SLOT,
                this.items.nextItem(view.page, last)
            );
        }
        inventory.setItem(PunishmentMenuLayout.CLOSE_SLOT, this.items.hubCloseItem());
        this.ignoreClose.add(player.getUniqueId());
        player.openInventory(inventory);
        this.ignoreClose.remove(player.getUniqueId());
    }

    private void showConfirm(Player player, View view, ActivePunishment active) {
        Holder holder = new Holder(player.getUniqueId(), true);
        Inventory inventory = Bukkit.createInventory(
            holder,
            PunishmentMenuLayout.CONFIRM_SIZE,
            LegacyText.inventoryTitle("<dark_gray>Revoke: <white>" + safe(active.targetName()) + "</white>")
        );
        holder.inventory(inventory);
        this.items.renderFrame(inventory);
        inventory.setItem(PunishmentMenuLayout.CONFIRM_INFO_SLOT, listItem(active, false));
        inventory.setItem(PunishmentMenuLayout.CONFIRM_REVOKE_SLOT, this.items.confirmRevokeItem());
        inventory.setItem(
            PunishmentMenuLayout.CONFIRM_FALSE_REVOKE_SLOT,
            this.items.confirmFalseRevokeItem()
        );
        inventory.setItem(PunishmentMenuLayout.CONFIRM_CANCEL_SLOT, this.items.confirmCancelItem());
        this.ignoreClose.add(player.getUniqueId());
        player.openInventory(inventory);
        this.ignoreClose.remove(player.getUniqueId());
    }

    private ItemStack listItem(ActivePunishment active, boolean canRevoke) {
        String name = active.targetName() == null || active.targetName().isBlank()
            ? active.targetKey()
            : active.targetName();
        ItemBuilder builder = ItemBuilder.of(icon(active.type()))
            .name("<gold>" + safe(name) + "</gold> <gray>—</gray> <yellow>" + active.type().name() + "</yellow>")
            .lore("<gray>Reason: <white>" + safe(active.reason()) + "</white></gray>")
            .lore("<gray>Left: <white>" + DurationFormatter.describe(active.expiresAt()) + "</white></gray>");
        if (canRevoke) {
            builder.lore("<yellow>Click to revoke</yellow>");
        }
        return builder.build();
    }

    private String icon(PunishmentType type) {
        return switch (type) {
            case BAN -> "REDSTONE_BLOCK";
            case MUTE -> "NOTE_BLOCK";
            case BLACKLIST -> "BARRIER";
            default -> "GRAY_DYE";
        };
    }

    private boolean canRevoke(Player player, PunishmentType type) {
        String permission = switch (type) {
            case BAN -> settings().commands().unbanPermission();
            case MUTE -> settings().commands().unmutePermission();
            case BLACKLIST -> settings().commands().unblacklistPermission();
            default -> null;
        };
        return permission != null && player.hasPermission(permission);
    }

    private CommandTarget targetOf(ActivePunishment active) {
        PunishmentTargetType type = active.targetKey() != null
            && active.targetKey().regionMatches(true, 0, "ip:", 0, 3)
            ? PunishmentTargetType.IP
            : PunishmentTargetType.PLAYER;
        String name = active.targetName() == null || active.targetName().isBlank()
            ? active.targetKey()
            : active.targetName();
        return new CommandTarget(type, active.targetId(), name, active.targetKey(), name);
    }

    private int lastPage(int size) {
        if (size <= 0) {
            return 0;
        }
        return (size - 1) / LIST_SLOTS.length;
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private PunishmentSettings settings() {
        return this.settings.get();
    }

    private static final class View {
        private final PunishmentType filter;
        private final int page;
        private final List<ActivePunishment> actives;
        private final Map<Integer, ActivePunishment> slots;
        private ActivePunishment pending;

        private View(
            PunishmentType filter,
            int page,
            List<ActivePunishment> actives,
            ActivePunishment pending
        ) {
            this.filter = filter;
            this.page = Math.max(0, page);
            this.actives = actives;
            this.slots = new HashMap<>();
            this.pending = pending;
        }
    }

    private static final class Holder implements InventoryHolder {
        private final UUID viewerId;
        private final boolean confirm;
        private Inventory inventory;

        private Holder(UUID viewerId, boolean confirm) {
            this.viewerId = viewerId;
            this.confirm = confirm;
        }

        private UUID viewerId() {
            return this.viewerId;
        }

        private boolean confirm() {
            return this.confirm;
        }

        private void inventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return this.inventory;
        }
    }
}
