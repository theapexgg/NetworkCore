package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTarget;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class PunishmentMenuService implements Listener {

    private static final int LADDER_HISTORY_LIMIT = 500;

    private final NetworkCorePlugin plugin;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;
    private final PunishmentServiceImpl punishmentService;
    private final MiniMessage miniMessage;
    private final Map<UUID, PunishmentMenuSession> sessions;
    private final Map<UUID, Long> clickCooldown;
    private final Set<UUID> ignoreClose;
    private final PunishmentReasonRegistry reasonRegistry;
    private final PunishmentLadderRegistry ladderRegistry;
    private final PunishmentMenuItems items;
    private final PunishmentMenuRenderer renderer;
    private final PunishmentMenuActionService actions;
    private final ActivePunishmentsMenu activeList;

    public PunishmentMenuService(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl punishmentService
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.punishmentService = punishmentService;
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
        this.clickCooldown = new ConcurrentHashMap<>();
        this.ignoreClose = ConcurrentHashMap.newKeySet();
        this.reasonRegistry = new PunishmentReasonRegistry(settings);
        this.ladderRegistry = new PunishmentLadderRegistry(settings);
        this.items = new PunishmentMenuItems(settings, messages);
        this.renderer = new PunishmentMenuRenderer(
            this.reasonRegistry,
            this.ladderRegistry,
            this.items
        );
        this.actions = new PunishmentMenuActionService(
            plugin,
            settings,
            messages,
            punishmentService,
            this.ladderRegistry
        );
        this.activeList = new ActivePunishmentsMenu(
            plugin,
            settings,
            messages,
            punishmentService,
            this.items,
            this.actions
        );
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
        this.activeList.register();
    }

    public void openActiveList(Player viewer, PunishmentType filter) {
        this.activeList.open(viewer, filter);
    }

    public void openPunish(Player viewer, CommandTarget target) {
        PunishmentMenuSession session = openSession(
            viewer,
            target,
            PunishmentMenuType.PUNISH,
            settings().gui().punishTitle(),
            PunishmentMenuLayout.PUNISH_SIZE
        );
        session.punishStage(PunishmentPunishStage.HUB);
        loadHubState(viewer, session);
    }

    public void openBan(Player viewer, CommandTarget target) {
        openLadder(viewer, target, PunishmentType.BAN);
    }

    public void openMute(Player viewer, CommandTarget target) {
        openLadder(viewer, target, PunishmentType.MUTE);
    }

    public void openHistory(Player viewer, CommandTarget target) {
        PunishmentMenuSession session = openSession(
            viewer,
            target,
            PunishmentMenuType.HISTORY,
            settings().gui().historyTitle(),
            PunishmentMenuLayout.HISTORY_SIZE
        );
        renderHistory(viewer, session);
    }

    public void openStaffHistory(Player viewer, CommandTarget target) {
        PunishmentMenuSession session = openSession(
            viewer,
            target,
            PunishmentMenuType.STAFF_HISTORY,
            settings().gui().staffHistoryTitle(),
            PunishmentMenuLayout.HISTORY_SIZE
        );
        renderHistory(viewer, session);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof PunishmentMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        PunishmentMenuSession session = this.sessions.get(player.getUniqueId());

        if (session == null || !holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        if (coolingDown(player)) {
            return;
        }

        handleClick(player, session, event.getRawSlot());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof PunishmentMenuHolder holder)) {
            return;
        }

        if (this.ignoreClose.remove(holder.viewerId())) {
            return;
        }

        this.sessions.remove(holder.viewerId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        this.sessions.remove(playerId);
        this.clickCooldown.remove(playerId);
        this.ignoreClose.remove(playerId);
    }

    private void openLadder(Player viewer, CommandTarget target, PunishmentType type) {
        PunishmentMenuSession session = openSession(
            viewer,
            target,
            PunishmentMenuType.PUNISH,
            ladderTitle(type, target),
            PunishmentMenuLayout.PUNISH_SIZE
        );
        session.selectedPunishType(type);
        session.punishStage(PunishmentPunishStage.LADDER);
        loadLadderHistory(viewer, session);
    }

    private PunishmentMenuSession openSession(
        Player viewer,
        CommandTarget target,
        PunishmentMenuType type,
        String title,
        int size
    ) {
        PunishmentMenuSession session = new PunishmentMenuSession(target, type);
        showInventory(viewer, session, title, size);
        return session;
    }

    private void showInventory(Player viewer, PunishmentMenuSession session, String title, int size) {
        this.ignoreClose.add(viewer.getUniqueId());
        PunishmentMenuHolder holder = new PunishmentMenuHolder(viewer.getUniqueId(), session.type());
        Inventory inventory = Bukkit.createInventory(
            holder,
            size,
            LegacyText.inventoryTitle(title(title, session.target()))
        );
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), session);
        this.items.renderFrame(inventory);
        viewer.openInventory(inventory);
        this.ignoreClose.remove(viewer.getUniqueId());
    }

    private void handleClick(Player player, PunishmentMenuSession session, int slot) {
        if (session.type() == PunishmentMenuType.PUNISH) {
            handlePunishClick(player, session, slot);
            return;
        }

        handleHistoryClick(player, session, slot);
    }

    private void handlePunishClick(Player player, PunishmentMenuSession session, int slot) {
        if (session.punishStage() == PunishmentPunishStage.CONFIRM) {
            handleConfirmClick(player, session, slot);
            return;
        }

        if (session.punishStage() == PunishmentPunishStage.LADDER) {
            handleLadderClick(player, session, slot);
            return;
        }

        handleHubClick(player, session, slot);
    }

    private void handleHubClick(Player player, PunishmentMenuSession session, int slot) {
        if (slot == PunishmentMenuLayout.CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        if (slot == PunishmentMenuLayout.BAN_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().banPermission())) {
                deny(player);
                return;
            }

            session.selectedPunishType(PunishmentType.BAN);
            session.punishStage(PunishmentPunishStage.LADDER);
            reopen(player, session, ladderTitle(PunishmentType.BAN, session.target()),
                PunishmentMenuLayout.PUNISH_SIZE);
            loadLadderHistory(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.MUTE_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().mutePermission())) {
                deny(player);
                return;
            }

            session.selectedPunishType(PunishmentType.MUTE);
            session.punishStage(PunishmentPunishStage.LADDER);
            reopen(player, session, ladderTitle(PunishmentType.MUTE, session.target()),
                PunishmentMenuLayout.PUNISH_SIZE);
            loadLadderHistory(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.BLACKLIST_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().blacklistPermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.BLACKLIST);
            return;
        }

        if (slot == PunishmentMenuLayout.KICK_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().kickPermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.KICK);
            return;
        }

        if (slot == PunishmentMenuLayout.WARN_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().warnPermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.WARN);
            return;
        }

        if (slot == PunishmentMenuLayout.HISTORY_SELECT_SLOT) {
            if (!player.hasPermission(settings().commands().historyPermission())) {
                deny(player);
                return;
            }

            player.closeInventory();
            openHistory(player, session.target());
            return;
        }

        if (slot == PunishmentMenuLayout.UNBAN_SLOT && session.activeBan()) {
            if (!player.hasPermission(settings().commands().unbanPermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.UNBAN);
            return;
        }

        if (slot == PunishmentMenuLayout.UNMUTE_SLOT && session.activeMute()) {
            if (!player.hasPermission(settings().commands().unmutePermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.UNMUTE);
            return;
        }

        if (slot == PunishmentMenuLayout.UNBLACKLIST_SLOT && session.activeBlacklist()) {
            if (!player.hasPermission(settings().commands().unblacklistPermission())) {
                deny(player);
                return;
            }

            openConfirm(player, session, PunishmentConfirmAction.UNBLACKLIST);
        }
    }

    private void handleLadderClick(Player player, PunishmentMenuSession session, int slot) {
        if (slot == PunishmentMenuLayout.LADDER_BACK_SLOT) {
            session.selectedPunishType(null);
            session.punishStage(PunishmentPunishStage.HUB);
            reopen(player, session, settings().gui().punishTitle(), PunishmentMenuLayout.PUNISH_SIZE);
            loadHubState(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT) {
            session.previousPage();
            this.renderer.renderPunish(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.PUNISH_NEXT_SLOT) {
            List<PunishmentLadder> ladders = this.renderer.ladders(session.selectedPunishType());
            session.nextPage(ladders.size(), PunishmentMenuLayout.LADDER_CONTENT_SLOTS.length);
            this.renderer.renderPunish(player, session);
            return;
        }

        String category = session.slotToCategory().get(slot);

        if (category == null || session.selectedPunishType() == null) {
            return;
        }

        this.actions.createFromLadder(
            player,
            session.target(),
            session.selectedPunishType(),
            category,
            session.ladderHistory()
        );
    }

    private void handleConfirmClick(Player player, PunishmentMenuSession session, int slot) {
        if (slot == PunishmentMenuLayout.CONFIRM_CANCEL_SLOT) {
            session.confirmAction(null);
            session.punishStage(PunishmentPunishStage.HUB);
            reopen(player, session, settings().gui().punishTitle(), PunishmentMenuLayout.PUNISH_SIZE);
            loadHubState(player, session);
            return;
        }

        PunishmentConfirmAction action = session.confirmAction();

        if (action == null) {
            return;
        }

        boolean falseRevoke = slot == PunishmentMenuLayout.CONFIRM_FALSE_REVOKE_SLOT;
        boolean confirm = slot == PunishmentMenuLayout.CONFIRM_APPLY_SLOT
            || slot == PunishmentMenuLayout.CONFIRM_REVOKE_SLOT
            || (falseRevoke && action.revoke());

        if (!confirm) {
            return;
        }

        if (action.revoke()) {
            this.actions.revoke(player, session.target(), action.type(), !falseRevoke, () -> {
                session.punishStage(PunishmentPunishStage.HUB);
                reopen(player, session, settings().gui().punishTitle(), PunishmentMenuLayout.PUNISH_SIZE);
                loadHubState(player, session);
            });
            return;
        }

        if (action == PunishmentConfirmAction.KICK || action == PunishmentConfirmAction.WARN) {
            Player online = session.target().uniqueId() == null
                ? null
                : Bukkit.getPlayer(session.target().uniqueId());

            if (online == null || !online.isOnline()) {
                this.messages.send(player, settings().messages().playerNotFound());
                session.punishStage(PunishmentPunishStage.HUB);
                reopen(player, session, settings().gui().punishTitle(), PunishmentMenuLayout.PUNISH_SIZE);
                loadHubState(player, session);
                return;
            }
        }

        String reason = switch (action) {
            case BLACKLIST -> "Blacklisted by staff";
            case KICK -> "Kicked by staff";
            case WARN -> "Warned by staff";
            default -> action.label();
        };
        this.actions.createInstant(player, session.target(), action.type(), reason);
    }

    private void openConfirm(
        Player player,
        PunishmentMenuSession session,
        PunishmentConfirmAction action
    ) {
        session.confirmAction(action);
        session.punishStage(PunishmentPunishStage.CONFIRM);
        reopen(
            player,
            session,
            "<dark_gray>Confirm " + action.label() + ": <white>{player}</white>",
            PunishmentMenuLayout.CONFIRM_SIZE
        );
        this.renderer.renderPunish(player, session);
    }

    private void handleHistoryClick(Player player, PunishmentMenuSession session, int slot) {
        if (slot == PunishmentMenuLayout.BACK_SLOT) {
            handleHistoryBack(player, session);
            return;
        }

        if (session.historyStage() == PunishmentHistoryStage.CATEGORY) {
            handleHistoryCategoryClick(player, session, slot);
            return;
        }

        if (session.historyStage() == PunishmentHistoryStage.STATUS) {
            handleHistoryStatusClick(player, session, slot);
            return;
        }

        if (slot == PunishmentMenuLayout.PREVIOUS_SLOT) {
            session.previousPage();
            renderHistory(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.NEXT_SLOT) {
            session.nextPage(Integer.MAX_VALUE, PunishmentMenuLayout.HISTORY_CONTENT_SLOTS.length);
            renderHistory(player, session);
        }
    }

    private void handleHistoryCategoryClick(
        Player player,
        PunishmentMenuSession session,
        int slot
    ) {
        int categoryIndex = arrayIndex(PunishmentMenuLayout.CATEGORY_SLOTS, slot);

        if (categoryIndex < 0) {
            return;
        }

        session.filter(PunishmentHistoryFilter.values()[categoryIndex]);
        renderHistory(player, session);
    }

    private void handleHistoryStatusClick(
        Player player,
        PunishmentMenuSession session,
        int slot
    ) {
        int statusIndex = arrayIndex(PunishmentMenuLayout.STATUS_SLOTS, slot);

        if (statusIndex < 0) {
            return;
        }

        session.status(PunishmentHistoryStatus.values()[statusIndex]);
        renderHistory(player, session);
    }

    private void handleHistoryBack(Player player, PunishmentMenuSession session) {
        if (session.historyStage() == PunishmentHistoryStage.RECORDS) {
            session.historyStage(PunishmentHistoryStage.STATUS);
            renderHistory(player, session);
            return;
        }

        if (session.historyStage() == PunishmentHistoryStage.STATUS) {
            session.historyStage(PunishmentHistoryStage.CATEGORY);
            renderHistory(player, session);
        }
    }

    private void renderHistory(Player player, PunishmentMenuSession session) {
        if (session.historyStage() != PunishmentHistoryStage.RECORDS) {
            this.renderer.renderHistory(player, session, List.of());
            return;
        }

        if (session.target().uniqueId() == null) {
            this.renderer.renderHistory(player, session, List.of());
            return;
        }

        int limit = PunishmentMenuLayout.HISTORY_CONTENT_SLOTS.length;
        int skip = session.page() * limit;

        if (session.type() == PunishmentMenuType.STAFF_HISTORY) {
            this.punishmentService.staffHistory(
                session.target().uniqueId(),
                session.filter().types(),
                session.status().activeState(),
                limit,
                skip
            ).whenComplete((records, throwable) -> renderHistoryResult(
                player,
                session,
                records,
                throwable
            ));
            return;
        }

        this.punishmentService.history(
            session.target().uniqueId(),
            session.filter().types(),
            session.status().activeState(),
            limit,
            skip
        ).whenComplete((records, throwable) -> renderHistoryResult(
            player,
            session,
            records,
            throwable
        ));
    }

    private void renderHistoryResult(
        Player player,
        PunishmentMenuSession session,
        List<PunishmentRecord> records,
        Throwable throwable
    ) {
        Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            this.renderer.renderHistory(player, session, records == null ? List.of() : records);
        });
    }

    private void loadHubState(Player player, PunishmentMenuSession session) {
        UUID targetId = session.target().uniqueId();

        if (targetId == null) {
            this.renderer.renderPunish(player, session);
            return;
        }

        this.punishmentService.active(targetId, PunishmentType.BAN)
            .thenCombine(this.punishmentService.active(targetId, PunishmentType.MUTE), (ban, mute) -> {
                session.active(PunishmentType.BAN, ban.isPresent());
                session.active(PunishmentType.MUTE, mute.isPresent());
                return this.punishmentService.active(targetId, PunishmentType.BLACKLIST);
            })
            .thenCompose(future -> future)
            .whenComplete((blacklist, throwable) -> Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (throwable == null && blacklist != null) {
                    session.active(PunishmentType.BLACKLIST, blacklist.isPresent());
                }

                if (this.sessions.get(player.getUniqueId()) != session) {
                    return;
                }

                this.renderer.renderPunish(player, session);
            }));
    }

    private void loadLadderHistory(Player player, PunishmentMenuSession session) {
        UUID targetId = session.target().uniqueId();

        if (targetId == null) {
            session.ladderHistory(List.of());
            this.renderer.renderPunish(player, session);
            return;
        }

        this.punishmentService.history(targetId, LADDER_HISTORY_LIMIT)
            .whenComplete((records, throwable) -> Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (this.sessions.get(player.getUniqueId()) != session) {
                    return;
                }

                session.ladderHistory(throwable != null || records == null ? List.of() : records);
                this.renderer.renderPunish(player, session);
            }));
    }

    private void reopen(Player player, PunishmentMenuSession session, String title, int size) {
        showInventory(player, session, title, size);
    }

    private void deny(Player player) {
        this.messages.send(player, settings().messages().noPermission());
    }

    private boolean coolingDown(Player player) {
        long now = System.currentTimeMillis();
        Long last = this.clickCooldown.get(player.getUniqueId());

        if (last != null && now - last < 350L) {
            return true;
        }

        this.clickCooldown.put(player.getUniqueId(), now);
        return false;
    }

    private String ladderTitle(PunishmentType type, CommandTarget target) {
        return "<dark_gray>" + type.name() + ": <white>{player}</white>";
    }

    private Component title(String template, CommandTarget target) {
        String parsed = template.replace("{player}", target.name());
        return this.miniMessage.deserialize(parsed);
    }

    private int arrayIndex(int[] slots, int slot) {
        return Arrays.stream(slots)
            .boxed()
            .toList()
            .indexOf(slot);
    }

    private PunishmentSettings settings() {
        return this.settings.get();
    }
}
