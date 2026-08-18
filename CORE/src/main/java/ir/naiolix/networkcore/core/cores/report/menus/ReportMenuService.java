package ir.naiolix.networkcore.core.cores.report.menus;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.report.ReportRecord;
import ir.naiolix.networkcore.api.report.ReportStatus;
import ir.naiolix.networkcore.configuration.settings.report.ReportSettings;
import ir.naiolix.networkcore.core.cores.report.message.ReportMessageService;
import ir.naiolix.networkcore.core.cores.report.service.ReportServiceImpl;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ReportMenuService implements Listener {

    private final NetworkCorePlugin plugin;
    private final ReportServiceImpl reports;
    private final ReportMessageService messages;
    private final FrequencyService frequency;
    private final Supplier<ReportSettings> settings;
    private final ReportMenuItems items;
    private final MiniMessage miniMessage;
    private final Map<UUID, ReportMenuSession> sessions;
    private final Set<UUID> reopening;

    public ReportMenuService(
        NetworkCorePlugin plugin,
        ReportServiceImpl reports,
        ReportMessageService messages,
        FrequencyService frequency,
        Supplier<ReportSettings> settings
    ) {
        this.plugin = plugin;
        this.reports = reports;
        this.messages = messages;
        this.frequency = frequency;
        this.settings = settings;
        this.items = new ReportMenuItems(settings);
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
        this.reopening = ConcurrentHashMap.newKeySet();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void open(Player viewer) {
        ReportMenuSession session = new ReportMenuSession();
        ReportMenuHolder holder = new ReportMenuHolder(viewer.getUniqueId());
        Inventory inventory = Bukkit.createInventory(
            holder,
            ReportMenuLayout.STATUS_SIZE,
            LegacyText.inventoryTitle(settings().gui().statusTitle())
        );
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), session);
        viewer.openInventory(inventory);
        renderStatusMenu(viewer, session);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ReportMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ReportMenuSession session = this.sessions.get(player.getUniqueId());

        if (session == null || !holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        handleClick(player, session, slot, event.getClick());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof ReportMenuHolder holder)) {
            return;
        }

        if (this.reopening.remove(holder.viewerId())) {
            return;
        }

        this.sessions.remove(holder.viewerId());
    }

    private void handleClick(
        Player player,
        ReportMenuSession session,
        int slot,
        ClickType click
    ) {
        if (session.selectingStatus()) {
            handleStatusClick(player, session, slot);
            return;
        }

        if (slot == ReportMenuLayout.BACK_SLOT) {
            session.backToStatuses();
            reopen(player, session, ReportMenuLayout.STATUS_SIZE, settings().gui().statusTitle());
            renderStatusMenu(player, session);
            return;
        }

        if (slot == ReportMenuLayout.PREVIOUS_SLOT) {
            session.previousPage();
            load(player, session);
            return;
        }

        if (slot == ReportMenuLayout.NEXT_SLOT) {
            session.nextPage(session.records().size(), pageSize());
            load(player, session);
            return;
        }

        handleRecordClick(player, session, slot, click);
    }

    private void handleStatusClick(Player player, ReportMenuSession session, int slot) {
        int index = Arrays.stream(ReportMenuLayout.STATUS_SLOTS)
            .boxed()
            .toList()
            .indexOf(slot);
        List<ReportStatus> statuses = statusOptions();

        if (index < 0 || index >= statuses.size()) {
            return;
        }

        ReportStatus status = statuses.get(index);
        session.status(status);
        reopen(player, session, ReportMenuLayout.LIST_SIZE, title(status));
        load(player, session);
    }

    private void handleRecordClick(
        Player player,
        ReportMenuSession session,
        int slot,
        ClickType click
    ) {
        int index = Arrays.stream(ReportMenuLayout.CONTENT_SLOTS)
            .boxed()
            .toList()
            .indexOf(slot);

        if (index < 0 || index >= session.records().size()) {
            return;
        }

        ReportRecord report = session.records().get(index);
        ReportStatus status = statusFromClick(click);
        this.reports.updateStatus(
            report.id(),
            status,
            player.getUniqueId(),
            player.getName()
        ).whenComplete((updated, throwable) -> Bukkit.getScheduler().runTask(
            this.plugin,
            () -> afterUpdate(player, session, report, status, throwable)
        ));
    }

    private void afterUpdate(
        Player player,
        ReportMenuSession session,
        ReportRecord report,
        ReportStatus status,
        Throwable throwable
    ) {
        if (throwable != null) {
            sendGuiMessage(player, settings().messages().updateFailed(), Map.of());
            return;
        }

        sendGuiMessage(player, settings().messages().statusUpdated(), Map.of(
            "player", report.targetName(),
            "status", status.name()
        ));
        load(player, session);
    }

    private void load(Player player, ReportMenuSession session) {
        int limit = pageSize();
        int skip = session.page() * limit;
        this.reports.reportsByStatus(List.of(session.status()), limit, skip)
            .whenComplete((records, throwable) -> Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (throwable != null) {
                    sendGuiMessage(player, settings().messages().loadFailed(), Map.of());
                    return;
                }

                session.records(records == null ? List.of() : records);
                renderList(player, session);
            }));
    }

    private void renderStatusMenu(Player player, ReportMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        inventory.clear();
        this.items.renderFrame(inventory);
        inventory.setItem(ReportMenuLayout.HEADER_SLOT, this.items.mainHeader());
        List<ReportStatus> statuses = statusOptions();

        for (int index = 0; index < statuses.size(); index++) {
            inventory.setItem(
                ReportMenuLayout.STATUS_SLOTS[index],
                this.items.status(statuses.get(index))
            );
        }
    }

    private void renderList(Player player, ReportMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        inventory.clear();
        this.items.renderFrame(inventory);
        inventory.setItem(ReportMenuLayout.HEADER_SLOT, this.items.header(
            session.status(),
            session.page()
        ));
        inventory.setItem(ReportMenuLayout.BACK_SLOT, this.items.back());

        if (session.page() > 0) {
            inventory.setItem(ReportMenuLayout.PREVIOUS_SLOT, this.items.previous(session.page()));
        }

        if (session.records().size() >= pageSize()) {
            inventory.setItem(ReportMenuLayout.NEXT_SLOT, this.items.next(session.page()));
        }

        if (session.records().isEmpty()) {
            inventory.setItem(22, this.items.empty(session.status()));
            return;
        }

        for (int index = 0; index < session.records().size(); index++) {
            inventory.setItem(
                ReportMenuLayout.CONTENT_SLOTS[index],
                this.items.report(session.records().get(index))
            );
        }
    }

    private void reopen(Player player, ReportMenuSession session, int size, String title) {
        UUID viewerId = player.getUniqueId();
        ReportMenuHolder holder = new ReportMenuHolder(viewerId);
        Inventory inventory = Bukkit.createInventory(
            holder,
            size,
            LegacyText.inventoryTitle(title)
        );
        holder.inventory(inventory);
        this.reopening.add(viewerId);
        player.openInventory(inventory);
        this.sessions.put(viewerId, session);
    }

    private void sendGuiMessage(
        Player player,
        String template,
        Map<String, String> replacements
    ) {
        if (!this.frequency.allow(
            player.getUniqueId(),
            FrequencyType.REPORT_GUI,
            settings().policy().guiMessageFrequency()
        )) {
            return;
        }

        this.messages.send(player, template, replacements);
    }

    private ReportStatus statusFromClick(ClickType click) {
        if (click.isRightClick()) {
            return ReportStatus.DELETED;
        }

        if (click.isShiftClick()) {
            return ReportStatus.ARCHIVED;
        }

        return ReportStatus.CLAIMED;
    }

    private List<ReportStatus> statusOptions() {
        return List.of(
            ReportStatus.OPEN,
            ReportStatus.CLAIMED,
            ReportStatus.ARCHIVED,
            ReportStatus.DELETED
        );
    }

    private String title(ReportStatus status) {
        return settings().gui().title().replace("{status}", status.name());
    }

    private int pageSize() {
        return Math.min(settings().policy().pageSize(), ReportMenuLayout.CONTENT_SLOTS.length);
    }

    private ReportSettings settings() {
        return this.settings.get();
    }
}
