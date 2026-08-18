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
import org.bukkit.inventory.Inventory;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
public final class PunishmentMenuService implements Listener {
    private final NetworkCorePlugin plugin;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;
    private final PunishmentServiceImpl punishmentService;
    private final MiniMessage miniMessage;
    private final Map<UUID, PunishmentMenuSession> sessions;
    private final PunishmentReasonRegistry reasonRegistry;
    private final PunishmentMenuItems items;
    private final PunishmentMenuRenderer renderer;
    private final PunishmentMenuActionService actions;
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
        this.reasonRegistry = new PunishmentReasonRegistry(settings);
        this.items = new PunishmentMenuItems(settings, messages);
        this.renderer = new PunishmentMenuRenderer(this.reasonRegistry, this.items);
        this.actions = new PunishmentMenuActionService(
            plugin,
            settings,
            messages,
            punishmentService,
            this.reasonRegistry
        );
    }
    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }
    public void openPunish(Player viewer, CommandTarget target) {
        PunishmentMenuSession session = openSession(
            viewer,
            target,
            PunishmentMenuType.PUNISH,
            settings().gui().punishTitle(),
            PunishmentMenuLayout.PUNISH_SIZE
        );
        this.renderer.renderPunish(viewer, session);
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

        handleClick(player, session, event.getRawSlot());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof PunishmentMenuHolder holder) {
            this.sessions.remove(holder.viewerId());
        }
    }

    private PunishmentMenuSession openSession(
        Player viewer,
        CommandTarget target,
        PunishmentMenuType type,
        String title,
        int size
    ) {
        PunishmentMenuSession session = new PunishmentMenuSession(target, type);
        PunishmentMenuHolder holder = new PunishmentMenuHolder(viewer.getUniqueId(), type);
        Inventory inventory = Bukkit.createInventory(holder, size, LegacyText.inventoryTitle(title(title, target)));
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), session);
        this.items.renderFrame(inventory);
        viewer.openInventory(inventory);
        return session;
    }

    private void handleClick(Player player, PunishmentMenuSession session, int slot) {
        if (session.type() == PunishmentMenuType.PUNISH) {
            handlePunishClick(player, session, slot);
            return;
        }

        handleHistoryClick(player, session, slot);
    }

    private void handlePunishClick(Player player, PunishmentMenuSession session, int slot) {
        if (slot == PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT) {
            session.previousPage();
            this.renderer.renderPunish(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.PUNISH_BACK_SLOT) {
            session.selectedPunishType(null);
            this.renderer.renderPunish(player, session);
            return;
        }

        if (session.selectedPunishType() == null) {
            handlePunishTypeClick(player, session, slot);
            return;
        }

        if (slot == PunishmentMenuLayout.PUNISH_NEXT_SLOT) {
            List<PunishmentReason> reasons = this.renderer.filteredReasons(
                session.selectedPunishType()
            );
            session.nextPage(reasons.size(), PunishmentMenuLayout.PUNISH_CONTENT_SLOTS.length);
            this.renderer.renderPunish(player, session);
            return;
        }

        handleReasonClick(player, session, slot);
    }

    private void handlePunishTypeClick(
        Player player,
        PunishmentMenuSession session,
        int slot
    ) {
        if (slot == PunishmentMenuLayout.BAN_SELECT_SLOT) {
            session.selectedPunishType(PunishmentType.BAN);
            this.renderer.renderPunish(player, session);
            return;
        }

        if (slot == PunishmentMenuLayout.MUTE_SELECT_SLOT) {
            session.selectedPunishType(PunishmentType.MUTE);
            this.renderer.renderPunish(player, session);
        }
    }

    private void handleReasonClick(Player player, PunishmentMenuSession session, int slot) {
        int index = contentIndex(slot);

        if (index < 0) {
            return;
        }

        List<PunishmentReason> reasons = this.renderer.filteredReasons(
            session.selectedPunishType()
        );
        int actualIndex = session.page()
            * PunishmentMenuLayout.PUNISH_CONTENT_SLOTS.length
            + index;

        if (actualIndex >= reasons.size()) {
            return;
        }

        this.actions.createFromReason(player, session.target(), reasons.get(actualIndex));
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

    private Component title(String template, CommandTarget target) {
        String parsed = template.replace("{player}", target.name());
        return this.miniMessage.deserialize(parsed);
    }

    private int contentIndex(int slot) {
        return arrayIndex(PunishmentMenuLayout.PUNISH_CONTENT_SLOTS, slot);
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
