package ir.naiolix.networkcore.core.cores.mod.menus;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.model.StaffModeAction;
import ir.naiolix.networkcore.core.cores.mod.service.FreezeService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ModTargetMenuService implements Listener {

    private static final int SIZE = 54;
    private static final int HEADER_SLOT = 4;
    private static final int SEARCH_SLOT = 49;
    private static final int PREVIOUS_SLOT = 45;
    private static final int NEXT_SLOT = 53;
    private static final int[] CONTENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43
    };

    private final NetworkCorePlugin plugin;
    private final Supplier<ModSettings> settings;
    private final FreezeService freezeService;
    private final ModMessageService messages;
    private final MiniMessage miniMessage;
    private final Map<UUID, ModTargetMenuSession> sessions;

    public ModTargetMenuService(
        NetworkCorePlugin plugin,
        Supplier<ModSettings> settings,
        FreezeService freezeService,
        ModMessageService messages
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.freezeService = freezeService;
        this.messages = messages;
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void open(Player viewer, StaffModeAction action) {
        if (action == StaffModeAction.EXIT) {
            return;
        }

        ModTargetMenuHolder holder = new ModTargetMenuHolder(viewer.getUniqueId());
        Inventory inventory = Bukkit.createInventory(holder, SIZE, LegacyText.inventoryTitle(title(action)));
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), new ModTargetMenuSession(action));
        viewer.openInventory(inventory);
        render(viewer, inventory, this.sessions.get(viewer.getUniqueId()));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ModTargetMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        ModTargetMenuSession session = this.sessions.get(player.getUniqueId());

        if (session == null) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        handleClick(player, event.getView().getTopInventory(), session, slot);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof ModTargetMenuHolder holder) {
            this.sessions.remove(holder.viewerId());
        }
    }

    private void handleClick(
        Player staff,
        Inventory inventory,
        ModTargetMenuSession session,
        int slot
    ) {
        if (slot == SEARCH_SLOT) {
            this.messages.send(staff, settings().messages().selectorSearch(), Map.of(
                "action",
                session.action() == StaffModeAction.FREEZE ? "freeze" : "inspect"
            ));
            return;
        }

        if (slot == PREVIOUS_SLOT) {
            session.previousPage();
            render(staff, inventory, session);
            return;
        }

        if (slot == NEXT_SLOT) {
            session.nextPage(targets(staff).size() - session.page() * CONTENT_SLOTS.length,
                CONTENT_SLOTS.length);
            render(staff, inventory, session);
            return;
        }

        int index = contentIndex(slot);

        if (index < 0) {
            return;
        }

        List<Player> targets = targets(staff);
        int targetIndex = session.page() * CONTENT_SLOTS.length + index;

        if (targetIndex < 0 || targetIndex >= targets.size()) {
            return;
        }

        Player target = targets.get(targetIndex);
        apply(staff, target, session.action());
    }

    private void apply(Player staff, Player target, StaffModeAction action) {
        staff.closeInventory();

        if (action == StaffModeAction.FREEZE) {
            toggleFreeze(staff, target);
            return;
        }

        if (action == StaffModeAction.INSPECT) {
            staff.openInventory(target.getInventory());
            this.messages.send(staff, settings().messages().inspected(), Map.of(
                "player",
                VisibilityNames.visibleName(target.getUniqueId(), target.getName())
            ));
        }
    }

    private void render(Player viewer, Inventory inventory, ModTargetMenuSession session) {
        inventory.clear();
        renderFrame(inventory);
        inventory.setItem(HEADER_SLOT, header(session.action(), session.page()));
        inventory.setItem(SEARCH_SLOT, search(session.action()));
        renderTargets(viewer, inventory, session);
    }

    private void renderTargets(Player viewer, Inventory inventory, ModTargetMenuSession session) {
        List<Player> targets = targets(viewer);
        int pageStart = session.page() * CONTENT_SLOTS.length;

        if (targets.isEmpty()) {
            inventory.setItem(22, empty());
            return;
        }

        for (int index = 0; index < CONTENT_SLOTS.length; index++) {
            int targetIndex = pageStart + index;

            if (targetIndex >= targets.size()) {
                break;
            }

            ItemStack item = head(targets.get(targetIndex), session.action());
            inventory.setItem(CONTENT_SLOTS[index], item);
        }

        if (session.page() > 0) {
            inventory.setItem(PREVIOUS_SLOT, arrow("Previous Page", session.page()));
        }

        if (pageStart + CONTENT_SLOTS.length < targets.size()) {
            inventory.setItem(NEXT_SLOT, arrow("Next Page", session.page() + 2));
        }
    }

    private void renderFrame(Inventory inventory) {
        ItemStack border = ItemBuilder.of("GRAY_STAINED_GLASS_PANE")
            .name("<gray> </gray>")
            .build();
        int bottom = inventory.getSize() - 9;

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot < 9 || slot >= bottom || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, border);
            }
        }
    }

    private ItemStack header(StaffModeAction action, int page) {
        String material = action == StaffModeAction.FREEZE
            ? "PACKED_ICE"
            : "SPYGLASS";
        return ItemBuilder.of(material)
            .name("<gold><bold>" + display(action) + "</bold></gold>")
            .lore("<gray>Select an online player.</gray>")
            .lore("<gray>Page <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    private ItemStack search(StaffModeAction action) {
        return ItemBuilder.of("OAK_SIGN")
            .name("<yellow>Search Player</yellow>")
            .lore("<gray>Click for the search command format.</gray>")
            .lore("<gray>Use <white>/" + command(action) + " <player></white>.</gray>")
            .build();
    }

    private ItemStack head(Player player, StaffModeAction action) {
        ItemStack item = ItemBuilder.of("PLAYER_HEAD")
            .name("<yellow>" + safe(VisibilityNames.visibleName(
                player.getUniqueId(),
                player.getName()
            )) + "</yellow>")
            .lore("<gray>Click to " + command(action) + " this player.</gray>")
            .build();
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        PlayerCompat.skullOwner(meta, player);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack empty() {
        return ItemBuilder.of("GRAY_DYE")
            .name("<gray>No Players</gray>")
            .lore(settings().messages().selectorEmpty())
            .build();
    }

    private ItemStack arrow(String name, int page) {
        return ItemBuilder.of(Material.ARROW)
            .name("<yellow>" + name + "</yellow>")
            .lore("<gray>Page <white>" + page + "</white></gray>")
            .build();
    }

    private List<Player> targets(Player viewer) {
        List<Player> targets = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getUniqueId().equals(viewer.getUniqueId())) {
                targets.add(player);
            }
        }

        targets.sort((first, second) -> String.CASE_INSENSITIVE_ORDER.compare(
            VisibilityNames.visibleName(first.getUniqueId(), first.getName()),
            VisibilityNames.visibleName(second.getUniqueId(), second.getName())
        ));
        return targets;
    }

    private int contentIndex(int slot) {
        for (int index = 0; index < CONTENT_SLOTS.length; index++) {
            if (CONTENT_SLOTS[index] == slot) {
                return index;
            }
        }

        return -1;
    }

    private void toggleFreeze(Player staff, Player target) {
        boolean frozen = this.freezeService.toggle(target.getUniqueId());

        if (frozen) {
            this.messages.send(staff, settings().messages().targetFrozen(), Map.of(
                "player",
                VisibilityNames.visibleName(target.getUniqueId(), target.getName())
            ));
            this.messages.send(target, settings().messages().frozen());
            return;
        }

        this.messages.send(staff, settings().messages().targetUnfrozen(), Map.of(
            "player",
            VisibilityNames.visibleName(target.getUniqueId(), target.getName())
        ));
        this.messages.send(target, settings().messages().unfrozen());
    }

    private String title(StaffModeAction action) {
        return "<dark_gray>Mod Mode • " + display(action) + "</dark_gray>";
    }

    private String display(StaffModeAction action) {
        return action == StaffModeAction.FREEZE ? "Freeze Player" : "Inspect Player";
    }

    private String command(StaffModeAction action) {
        return action == StaffModeAction.FREEZE ? "freeze" : "inspect";
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private ModSettings settings() {
        return this.settings.get();
    }
}
