package ir.naiolix.networkcore.core.cores.utility.visibility.menu;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityState;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankMeta;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankProvider;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class VisibilityMenuService implements Listener {

    private static final int LARGE_SIZE = 54;
    private static final int SMALL_SIZE = 27;
    private static final int HEADER_SLOT = 4;
    private static final int HELP_SLOT = 49;
    private static final int PREVIOUS_SLOT = 45;
    private static final int NEXT_SLOT = 53;
    private static final int EDIT_NAME_SLOT = 11;
    private static final int EDIT_RANK_SLOT = 13;
    private static final int EDIT_RESET_SLOT = 15;
    private static final int EDIT_BACK_SLOT = 22;
    private static final int RANK_BACK_SLOT = 49;
    private static final int[] CONTENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43
    };

    private final NetworkCorePlugin plugin;
    private final Supplier<UtilitySettings> settings;
    private final UtilityMessageService messages;
    private final VisibilityService visibility;
    private final DisguiseRankProvider ranks;
    private final MiniMessage miniMessage;
    private final Map<UUID, VisibilityMenuSession> sessions;
    private final Set<UUID> reopening;

    public VisibilityMenuService(
        NetworkCorePlugin plugin,
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        VisibilityService visibility,
        DisguiseRankProvider ranks
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.visibility = visibility;
        this.ranks = ranks;
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
        this.reopening = ConcurrentHashMap.newKeySet();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void openVanish(Player viewer) {
        open(viewer, new VisibilityMenuSession(VisibilityMenuType.VANISH));
    }

    public void openDisguise(Player viewer) {
        open(viewer, new VisibilityMenuSession(VisibilityMenuType.DISGUISE));
    }

    public void openEdit(Player viewer, Player target) {
        open(viewer, new VisibilityMenuSession(
            VisibilityMenuType.DISGUISE_EDIT,
            target.getUniqueId(),
            displayName(target)
        ));
    }

    private void openRank(Player viewer, Player target) {
        open(viewer, new VisibilityMenuSession(
            VisibilityMenuType.DISGUISE_RANK,
            target.getUniqueId(),
            displayName(target)
        ));
    }

    private void open(Player viewer, VisibilityMenuSession session) {
        VisibilityMenuHolder holder = new VisibilityMenuHolder(viewer.getUniqueId(), session.type());
        Inventory inventory = Bukkit.createInventory(
            holder,
            size(session),
            LegacyText.inventoryTitle(title(session))
        );
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), session);
        render(viewer, inventory, session);
        viewer.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof VisibilityMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        VisibilityMenuSession session = this.sessions.get(player.getUniqueId());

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
        if (!(event.getInventory().getHolder() instanceof VisibilityMenuHolder holder)) {
            return;
        }

        if (this.reopening.contains(holder.viewerId())) {
            return;
        }

        this.sessions.remove(holder.viewerId());
    }

    private void handleClick(Player viewer, Inventory inventory, VisibilityMenuSession session, int slot) {
        switch (session.type()) {
            case DISGUISE_EDIT -> handleEdit(viewer, session, slot);
            case DISGUISE_RANK -> handleRankMenu(viewer, inventory, session, slot);
            case VANISH, DISGUISE -> handlePlayerMenu(viewer, inventory, session, slot);
        }
    }

    private void handlePlayerMenu(
        Player viewer,
        Inventory inventory,
        VisibilityMenuSession session,
        int slot
    ) {
        if (slot == HELP_SLOT) {
            sendHelp(viewer, session.type());
            return;
        }

        if (slot == PREVIOUS_SLOT) {
            session.previousPage();
            render(viewer, inventory, session);
            return;
        }

        if (slot == NEXT_SLOT) {
            session.nextPage(totalItems(session), CONTENT_SLOTS.length);
            render(viewer, inventory, session);
            return;
        }

        int index = contentIndex(slot);

        if (index < 0) {
            return;
        }

        List<Player> targets = targets();
        int targetIndex = session.page() * CONTENT_SLOTS.length + index;

        if (targetIndex < 0 || targetIndex >= targets.size()) {
            return;
        }

        Player target = targets.get(targetIndex);

        if (session.type() == VisibilityMenuType.VANISH) {
            toggleVanish(viewer, target);
            render(viewer, inventory, session);
            return;
        }

        reopen(viewer, () -> openEdit(viewer, target));
    }

    private void handleEdit(Player viewer, VisibilityMenuSession session, int slot) {
        Optional<Player> target = target(session);

        if (target.isEmpty()) {
            this.messages.send(viewer, this.settings.get().messages().playerNotFound());
            viewer.closeInventory();
            return;
        }

        if (slot == EDIT_NAME_SLOT) {
            this.messages.send(viewer, "<gray>Use <yellow>/disguise player "
                + safe(target.get().getName()) + " <name> [rank]</yellow><gray>.");
            return;
        }

        if (slot == EDIT_RANK_SLOT) {
            reopen(viewer, () -> openRank(viewer, target.get()));
            return;
        }

        if (slot == EDIT_RESET_SLOT) {
            this.visibility.undisguise(target.get());
            this.messages.send(viewer, "<gray>Disguise reset for <yellow>{player}</yellow><gray>.",
                Map.of("player", VisibilityNames.visibleName(
                    target.get().getUniqueId(), target.get().getName())));
            reopen(viewer, () -> openDisguise(viewer));
            return;
        }

        if (slot == EDIT_BACK_SLOT) {
            reopen(viewer, () -> openDisguise(viewer));
        }
    }

    private void handleRankMenu(Player viewer, Inventory inventory, VisibilityMenuSession session, int slot) {
        if (slot == PREVIOUS_SLOT) {
            session.previousPage();
            render(viewer, inventory, session);
            return;
        }

        if (slot == NEXT_SLOT) {
            session.nextPage(totalItems(session), CONTENT_SLOTS.length);
            render(viewer, inventory, session);
            return;
        }

        if (slot == RANK_BACK_SLOT) {
            target(session).ifPresent(target -> reopen(viewer, () -> openEdit(viewer, target)));
            return;
        }

        int index = contentIndex(slot);

        if (index >= 0) {
            handleRankClick(viewer, session, index);
        }
    }

    private void handleRankClick(Player viewer, VisibilityMenuSession session, int index) {
        Optional<Player> target = target(session);

        if (target.isEmpty()) {
            this.messages.send(viewer, this.settings.get().messages().playerNotFound());
            return;
        }

        List<DisguiseRankMeta> ranks = this.ranks.ranks(target.get().getUniqueId());
        int rankIndex = session.page() * CONTENT_SLOTS.length + index;

        if (rankIndex < 0 || rankIndex >= ranks.size()) {
            return;
        }

        DisguiseRankMeta rank = ranks.get(rankIndex);
        String name = this.visibility.state(target.get().getUniqueId())
            .map(VisibilityState::visibleName)
            .orElse(target.get().getName());
        this.visibility.disguise(target.get(), name, rank.name());
        this.messages.send(viewer, "<gray>Disguise rank for <yellow>{player}</yellow> "
            + "<gray>is now <yellow>{rank}</yellow><gray>.", Map.of(
            "player", VisibilityNames.visibleName(target.get().getUniqueId(), target.get().getName()),
            "rank", rank.name()
        ));
        reopen(viewer, () -> openEdit(viewer, target.get()));
    }

    private void render(Player viewer, Inventory inventory, VisibilityMenuSession session) {
        inventory.clear();
        frame(inventory);
        inventory.setItem(HEADER_SLOT, header(session));

        switch (session.type()) {
            case DISGUISE_EDIT -> renderEdit(inventory, session);
            case DISGUISE_RANK -> renderRanks(inventory, session);
            case VANISH, DISGUISE -> {
                inventory.setItem(HELP_SLOT, helpItem(session.type()));
                renderPlayers(inventory, session);
            }
        }
    }

    private void renderPlayers(Inventory inventory, VisibilityMenuSession session) {
        List<Player> targets = targets();
        int pageStart = session.page() * CONTENT_SLOTS.length;

        if (targets.isEmpty()) {
            inventory.setItem(22, empty("No online players."));
            return;
        }

        for (int index = 0; index < CONTENT_SLOTS.length; index++) {
            int targetIndex = pageStart + index;

            if (targetIndex >= targets.size()) {
                break;
            }

            inventory.setItem(CONTENT_SLOTS[index], head(targets.get(targetIndex), session.type()));
        }

        pageButtons(inventory, session, targets.size());
    }

    private void renderEdit(Inventory inventory, VisibilityMenuSession session) {
        Player target = target(session).orElse(null);

        if (target == null) {
            inventory.setItem(13, empty("Target is offline."));
            inventory.setItem(EDIT_BACK_SLOT, arrow("Back", 0));
            return;
        }

        inventory.setItem(EDIT_NAME_SLOT, ItemBuilder.of(Material.NAME_TAG)
            .name("<yellow>Name</yellow>")
            .lore("<gray>Current: <white>" + safe(displayName(target)) + "</white></gray>")
            .lore("<gray>/disguise player " + safe(target.getName()) + " <name> [rank]</gray>")
            .build());
        inventory.setItem(EDIT_RANK_SLOT, ItemBuilder.of(Material.EMERALD)
            .name("<yellow>Rank</yellow>")
            .lore("<gray>Current: <white>" + safe(rank(target)) + "</white></gray>")
            .lore("<gray>Click to choose.</gray>")
            .build());
        inventory.setItem(EDIT_RESET_SLOT, ItemBuilder.of(Material.BARRIER)
            .name("<red>Reset</red>")
            .lore("<gray>Remove disguise.</gray>")
            .build());
        inventory.setItem(EDIT_BACK_SLOT, arrow("Back", 0));
    }

    private void renderRanks(Inventory inventory, VisibilityMenuSession session) {
        Player target = target(session).orElse(null);

        if (target == null) {
            inventory.setItem(22, empty("Target is offline."));
            inventory.setItem(RANK_BACK_SLOT, arrow("Back", 0));
            return;
        }

        List<DisguiseRankMeta> ranks = this.ranks.ranks(target.getUniqueId());
        int pageStart = session.page() * CONTENT_SLOTS.length;

        if (ranks.isEmpty()) {
            inventory.setItem(22, empty("No ranks found."));
        }

        for (int index = 0; index < CONTENT_SLOTS.length; index++) {
            int rankIndex = pageStart + index;

            if (rankIndex >= ranks.size()) {
                break;
            }

            inventory.setItem(CONTENT_SLOTS[index], rankItem(ranks.get(rankIndex)));
        }

        inventory.setItem(RANK_BACK_SLOT, arrow("Back", 0));
        pageButtons(inventory, session, ranks.size());
    }

    private ItemStack rankItem(DisguiseRankMeta rank) {
        return ItemBuilder.of(Material.NAME_TAG)
            .name("<yellow>" + safe(rank.name()) + "</yellow>")
            .lore("<gray>Weight: <white>" + rank.weight() + "</white></gray>")
            .lore(metaLine("Prefix", rank.prefix()))
            .lore(metaLine("Suffix", rank.suffix()))
            .lore("<gray>Click to select.</gray>")
            .build();
    }

    private ItemStack head(Player player, VisibilityMenuType type) {
        ItemStack item = ItemBuilder.of("PLAYER_HEAD")
            .name("<yellow>" + safe(displayName(player)) + "</yellow>")
            .lore(statusLine(player))
            .lore(realLine(player))
            .lore(rankLine(player))
            .lore(type == VisibilityMenuType.VANISH
                ? "<gray>Click to toggle.</gray>"
                : "<gray>Click to edit.</gray>")
            .build();
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        PlayerCompat.skullOwner(meta, player);
        item.setItemMeta(meta);
        return item;
    }

    private void toggleVanish(Player viewer, Player target) {
        boolean next = !this.visibility.isVanished(target.getUniqueId());
        this.visibility.setVanish(target, next, true);
        this.messages.send(viewer, next
            ? "<gray>Vanish enabled for <yellow>{player}</yellow><gray>."
            : "<gray>Vanish disabled for <yellow>{player}</yellow><gray>.",
            Map.of("player", VisibilityNames.visibleName(target.getUniqueId(), target.getName())));
    }

    private void pageButtons(Inventory inventory, VisibilityMenuSession session, int total) {
        if (session.page() > 0) {
            inventory.setItem(PREVIOUS_SLOT, arrow("Previous", session.page()));
        }

        if (session.page() * CONTENT_SLOTS.length + CONTENT_SLOTS.length < total) {
            inventory.setItem(NEXT_SLOT, arrow("Next", session.page() + 2));
        }
    }

    private void frame(Inventory inventory) {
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

    private ItemStack header(VisibilityMenuSession session) {
        String material = session.type() == VisibilityMenuType.VANISH ? "ENDER_EYE"
            : "NAME_TAG";
        return ItemBuilder.of(material)
            .name("<gold>" + titleName(session) + "</gold>")
            .lore("<gray>Minimal visibility control.</gray>")
            .lore("<gray>Page <white>" + (session.page() + 1) + "</white></gray>")
            .build();
    }

    private ItemStack helpItem(VisibilityMenuType type) {
        return ItemBuilder.of("OAK_SIGN")
            .name("<yellow>Help</yellow>")
            .lore("<gray>Click for commands.</gray>")
            .lore("<gray>" + command(type) + "</gray>")
            .build();
    }

    private ItemStack empty(String text) {
        return ItemBuilder.of("GRAY_DYE")
            .name("<gray>Empty</gray>")
            .lore("<gray>" + safe(text) + "</gray>")
            .build();
    }

    private ItemStack arrow(String name, int page) {
        return ItemBuilder.of(Material.ARROW)
            .name("<yellow>" + name + "</yellow>")
            .lore(page > 0 ? "<gray>Page <white>" + page + "</white></gray>" : "<gray>Return.</gray>")
            .build();
    }

    private List<Player> targets() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.sort(Comparator.comparing(this::displayName, String.CASE_INSENSITIVE_ORDER));
        return players;
    }

    private Optional<Player> target(VisibilityMenuSession session) {
        if (session.targetId() == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(Bukkit.getPlayer(session.targetId()));
    }

    private int totalItems(VisibilityMenuSession session) {
        if (session.type() == VisibilityMenuType.DISGUISE_RANK) {
            return target(session).map(target -> this.ranks.ranks(target.getUniqueId()).size()).orElse(0);
        }

        return targets().size();
    }

    private void sendHelp(Player viewer, VisibilityMenuType type) {
        if (type == VisibilityMenuType.VANISH) {
            this.messages.send(viewer, this.settings.get().messages().helpVanish());
            return;
        }

        this.messages.send(viewer, this.settings.get().messages().helpDisguise());
    }

    private int contentIndex(int slot) {
        for (int index = 0; index < CONTENT_SLOTS.length; index++) {
            if (CONTENT_SLOTS[index] == slot) {
                return index;
            }
        }

        return -1;
    }

    private int size(VisibilityMenuSession session) {
        return session.type() == VisibilityMenuType.DISGUISE_EDIT ? SMALL_SIZE : LARGE_SIZE;
    }

    private String title(VisibilityMenuSession session) {
        return "<dark_gray>" + titleName(session) + "</dark_gray>";
    }

    private String titleName(VisibilityMenuSession session) {
        return switch (session.type()) {
            case VANISH -> "Vanish";
            case DISGUISE -> "Disguise";
            case DISGUISE_EDIT -> "Edit " + session.targetName();
            case DISGUISE_RANK -> "Ranks";
        };
    }

    private String command(VisibilityMenuType type) {
        return type == VisibilityMenuType.VANISH ? "/vanish panel"
            : "/disguise player <player> <name> [rank]";
    }

    private String displayName(Player player) {
        return this.visibility.state(player.getUniqueId())
            .map(VisibilityState::visibleName)
            .orElse(player.getName());
    }

    private String statusLine(Player player) {
        boolean vanished = this.visibility.isVanished(player.getUniqueId());
        boolean disguised = this.visibility.state(player.getUniqueId())
            .map(VisibilityState::disguised).orElse(false);
        return "<gray>Status: " + (vanished ? "<green>vanished" : "<gray>visible")
            + " <dark_gray>|</dark_gray> " + (disguised ? "<green>disguised" : "<gray>normal");
    }

    private String realLine(Player player) {
        return "<gray>Real: <white>" + safe(player.getName()) + "</white></gray>";
    }

    private String rankLine(Player player) {
        return "<gray>Rank: <white>" + safe(rank(player)) + "</white></gray>";
    }

    private String rank(Player player) {
        return this.visibility.state(player.getUniqueId())
            .filter(VisibilityState::disguised)
            .map(VisibilityState::rank)
            .orElse(this.ranks.bestGroup(player.getUniqueId()));
    }

    private String metaLine(String label, String value) {
        return value == null || value.isBlank()
            ? "<gray>" + label + ": <dark_gray>none</dark_gray></gray>"
            : "<gray>" + label + ": <white>" + safe(value) + "</white></gray>";
    }

    private void reopen(Player viewer, Runnable action) {
        this.reopening.add(viewer.getUniqueId());
        Bukkit.getScheduler().runTask(this.plugin, () -> {
            try {
                action.run();
            } finally {
                Bukkit.getScheduler().runTaskLater(
                    this.plugin,
                    () -> this.reopening.remove(viewer.getUniqueId()),
                    1L
                );
            }
        });
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
