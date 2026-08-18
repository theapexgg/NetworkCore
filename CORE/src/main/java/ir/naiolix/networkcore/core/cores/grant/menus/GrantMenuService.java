package ir.naiolix.networkcore.core.cores.grant.menus;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.grant.commands.GrantCommand;
import ir.naiolix.networkcore.core.cores.grant.message.GrantMessageService;
import ir.naiolix.networkcore.core.cores.grant.model.GrantTarget;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class GrantMenuService implements Listener {

    private final NetworkCorePlugin plugin;
    private final Supplier<GrantSettings> settings;
    private final GrantMessageService messages;
    private final GrantRankRegistry ranks;
    private final GrantMenuItems items;
    private final MiniMessage miniMessage;
    private final Map<UUID, GrantMenuSession> sessions;
    private GrantCommand command;

    public GrantMenuService(
        NetworkCorePlugin plugin,
        Supplier<GrantSettings> settings,
        GrantMessageService messages,
        GrantRankRegistry ranks
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.ranks = ranks;
        this.items = new GrantMenuItems(settings, messages);
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
    }

    public void command(GrantCommand command) {
        this.command = command;
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void open(Player viewer, GrantTarget target) {
        GrantMenuSession session = new GrantMenuSession(target);
        GrantMenuHolder holder = new GrantMenuHolder(viewer.getUniqueId());
        Inventory inventory = Bukkit.createInventory(
            holder,
            GrantMenuLayout.SIZE,
            LegacyText.inventoryTitle(title(settings().gui().title(), target))
        );
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), session);
        viewer.openInventory(inventory);
        render(viewer, session);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GrantMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        GrantMenuSession session = this.sessions.get(player.getUniqueId());

        if (session == null || !holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        handleClick(player, session, event.getRawSlot());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof GrantMenuHolder holder) {
            this.sessions.remove(holder.viewerId());
        }
    }

    private void handleClick(Player player, GrantMenuSession session, int slot) {
        if (slot == GrantMenuLayout.PREVIOUS_SLOT) {
            session.previousPage();
            render(player, session);
            return;
        }

        if (slot == GrantMenuLayout.NEXT_SLOT) {
            session.nextPage(totalEntries(session), GrantMenuLayout.PAGE_SIZE);
            render(player, session);
            return;
        }

        if (slot == GrantMenuLayout.BACK_SLOT && session.stage() == GrantMenuStage.DURATIONS) {
            session.backToRanks();
            render(player, session);
            return;
        }

        int[] slots = visibleSlots(session);
        int index = arrayIndex(slots, slot);

        if (index < 0) {
            return;
        }

        if (session.stage() == GrantMenuStage.RANKS) {
            handleRankClick(player, session, index);
            return;
        }

        handleDurationClick(player, session, index);
    }

    private void handleRankClick(Player player, GrantMenuSession session, int index) {
        List<GrantRankOption> rankList = permittedRanks(player);
        int actualIndex = session.page() * GrantMenuLayout.PAGE_SIZE + index;

        if (actualIndex >= rankList.size()) {
            return;
        }

        session.selectedRank(rankList.get(actualIndex));
        render(player, session);
    }

    private void handleDurationClick(Player player, GrantMenuSession session, int index) {
        GrantRankOption rank = session.selectedRank();
        int actualIndex = session.page() * GrantMenuLayout.PAGE_SIZE + index;

        if (rank == null || actualIndex >= rank.durations().size()) {
            return;
        }

        Duration duration = rank.durations().get(actualIndex);
        player.closeInventory();
        this.command.grant(player, session.target(), rank, duration, rank.defaultReason());
    }

    private void render(Player player, GrantMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        clear(inventory);
        this.items.renderFrame(inventory);
        inventory.setItem(GrantMenuLayout.INFO_SLOT, this.items.headerItem(
            session.target().name(),
            session.stage() == GrantMenuStage.RANKS ? "Real LuckPerms Ranks" : "Grant Duration"
        ));

        if (session.stage() == GrantMenuStage.RANKS) {
            renderRanks(player, inventory, session);
            return;
        }

        renderDurations(inventory, session);
    }

    private void renderRanks(Player player, Inventory inventory, GrantMenuSession session) {
        List<GrantRankOption> rankList = permittedRanks(player);
        renderPageControls(inventory, session.page(), rankList.size(), false);

        if (rankList.isEmpty()) {
            inventory.setItem(GrantMenuLayout.EMPTY_SLOT, this.items.noRanksItem());
            return;
        }

        int[] slots = visibleSlots(session);

        for (int index = 0; index < slots.length; index++) {
            int actualIndex = session.page() * GrantMenuLayout.PAGE_SIZE + index;

            if (actualIndex >= rankList.size()) {
                break;
            }

            inventory.setItem(slots[index], this.items.rankItem(rankList.get(actualIndex)));
        }
    }

    private void renderDurations(Inventory inventory, GrantMenuSession session) {
        GrantRankOption rank = session.selectedRank();
        List<Duration> durations = rank == null ? List.of() : rank.durations();
        renderPageControls(inventory, session.page(), durations.size(), true);
        int[] slots = visibleSlots(session);

        for (int index = 0; index < slots.length; index++) {
            int actualIndex = session.page() * GrantMenuLayout.PAGE_SIZE + index;

            if (actualIndex >= durations.size()) {
                break;
            }

            inventory.setItem(slots[index], this.items.durationItem(durations.get(actualIndex)));
        }
    }

    private void renderPageControls(
        Inventory inventory,
        int page,
        int totalEntries,
        boolean back
    ) {
        if (page > 0) {
            inventory.setItem(GrantMenuLayout.PREVIOUS_SLOT, this.items.previousItem(page));
        }

        if ((page + 1) * GrantMenuLayout.PAGE_SIZE < totalEntries) {
            inventory.setItem(GrantMenuLayout.NEXT_SLOT, this.items.nextItem(page));
        }

        if (back) {
            inventory.setItem(GrantMenuLayout.BACK_SLOT, this.items.backItem());
        }
    }

    private int totalEntries(GrantMenuSession session) {
        if (session.stage() == GrantMenuStage.RANKS) {
            return this.ranks.ranks().size();
        }

        GrantRankOption selected = session.selectedRank();
        return selected == null ? 0 : selected.durations().size();
    }

    private int[] visibleSlots(GrantMenuSession session) {
        int remaining = totalEntries(session) - session.page() * GrantMenuLayout.PAGE_SIZE;
        return GrantMenuLayout.contentSlots(Math.min(GrantMenuLayout.PAGE_SIZE, remaining));
    }

    private void clear(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, null);
        }
    }

    private int arrayIndex(int[] slots, int slot) {
        return Arrays.stream(slots)
            .boxed()
            .toList()
            .indexOf(slot);
    }

    private List<GrantRankOption> permittedRanks(Player player) {
        return this.ranks.ranks().stream()
            .filter(rank -> canGrant(player, rank))
            .toList();
    }

    private boolean canGrant(Player player, GrantRankOption rank) {
        String permission = rank.permission();
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    private Component title(String template, GrantTarget target) {
        return this.miniMessage.deserialize(template.replace("{player}", target.name()));
    }

    private GrantSettings settings() {
        return this.settings.get();
    }
}
