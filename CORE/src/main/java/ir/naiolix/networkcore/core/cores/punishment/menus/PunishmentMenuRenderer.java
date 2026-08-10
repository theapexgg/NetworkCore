package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class PunishmentMenuRenderer {

    private final PunishmentReasonRegistry reasonRegistry;
    private final PunishmentMenuItems items;

    public PunishmentMenuRenderer(
        PunishmentReasonRegistry reasonRegistry,
        PunishmentMenuItems items
    ) {
        this.reasonRegistry = reasonRegistry;
        this.items = items;
    }

    public void renderPunish(Player player, PunishmentMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        clearInventory(inventory);
        this.items.renderFrame(inventory);
        inventory.setItem(
            PunishmentMenuLayout.INFO_SLOT,
            this.items.headerItem(session.target().name(), punishContext(session))
        );

        if (session.selectedPunishType() == null) {
            renderPunishTypeSelection(inventory);
            return;
        }

        renderPunishReasons(inventory, session);
    }

    public void renderHistory(
        Player player,
        PunishmentMenuSession session,
        List<PunishmentRecord> records
    ) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        clearInventory(inventory);
        this.items.renderFrame(inventory);
        inventory.setItem(
            PunishmentMenuLayout.INFO_SLOT,
            this.items.headerItem(session.target().name(), historyContext(session))
        );

        if (session.historyStage() == PunishmentHistoryStage.CATEGORY) {
            renderHistoryCategories(inventory);
            return;
        }

        if (session.historyStage() == PunishmentHistoryStage.STATUS) {
            renderHistoryStatuses(inventory, session);
            renderNavigation(inventory, session.page(), 0, true, false);
            return;
        }

        renderHistoryRecords(inventory, session, records);
        renderNavigation(inventory, session.page(), records.size(), true, false);
    }

    public List<PunishmentReason> filteredReasons(PunishmentType type) {
        return this.reasonRegistry.reasons()
            .stream()
            .filter(reason -> reason.type() == type)
            .toList();
    }

    private void renderPunishTypeSelection(Inventory inventory) {
        inventory.setItem(
            PunishmentMenuLayout.BAN_SELECT_SLOT,
            this.items.selectTypeItem(PunishmentType.BAN)
        );
        inventory.setItem(
            PunishmentMenuLayout.MUTE_SELECT_SLOT,
            this.items.selectTypeItem(PunishmentType.MUTE)
        );
    }

    private void renderPunishReasons(Inventory inventory, PunishmentMenuSession session) {
        List<PunishmentReason> reasons = filteredReasons(session.selectedPunishType());
        int[] slots = PunishmentMenuLayout.PUNISH_CONTENT_SLOTS;
        int start = session.page() * slots.length;

        for (int i = 0; i < slots.length; i++) {
            int index = start + i;

            if (index >= reasons.size()) {
                break;
            }

            inventory.setItem(slots[i], this.items.reasonItem(reasons.get(index)));
        }

        if (reasons.isEmpty()) {
            inventory.setItem(13, this.items.emptyReasonsItem(session.selectedPunishType()));
        }

        renderNavigation(inventory, session.page(), reasons.size(), true, true);
    }

    private void renderHistoryCategories(Inventory inventory) {
        PunishmentHistoryFilter[] filters = PunishmentHistoryFilter.values();

        for (int i = 0; i < filters.length; i++) {
            inventory.setItem(
                PunishmentMenuLayout.CATEGORY_SLOTS[i],
                this.items.categoryMenuItem(filters[i])
            );
        }
    }

    private void renderHistoryStatuses(Inventory inventory, PunishmentMenuSession session) {
        PunishmentHistoryStatus[] statuses = PunishmentHistoryStatus.values();

        for (int i = 0; i < statuses.length; i++) {
            inventory.setItem(
                PunishmentMenuLayout.STATUS_SLOTS[i],
                this.items.statusMenuItem(statuses[i], session.filter())
            );
        }
    }

    private void renderHistoryRecords(
        Inventory inventory,
        PunishmentMenuSession session,
        List<PunishmentRecord> records
    ) {
        int[] slots = PunishmentMenuLayout.HISTORY_CONTENT_SLOTS;

        for (int i = 0; i < Math.min(records.size(), slots.length); i++) {
            inventory.setItem(slots[i], this.items.historyItem(records.get(i)));
        }

        if (records.isEmpty()) {
            inventory.setItem(22, this.items.emptyHistoryItem(session));
        }
    }

    private void renderNavigation(
        Inventory inventory,
        int page,
        int entriesOnPage,
        boolean back,
        boolean punishMenu
    ) {
        int previousSlot = punishMenu
            ? PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT
            : PunishmentMenuLayout.PREVIOUS_SLOT;
        int backSlot = punishMenu
            ? PunishmentMenuLayout.PUNISH_BACK_SLOT
            : PunishmentMenuLayout.BACK_SLOT;
        int nextSlot = punishMenu
            ? PunishmentMenuLayout.PUNISH_NEXT_SLOT
            : PunishmentMenuLayout.NEXT_SLOT;
        int pageSize = punishMenu
            ? PunishmentMenuLayout.PUNISH_CONTENT_SLOTS.length
            : PunishmentMenuLayout.HISTORY_CONTENT_SLOTS.length;

        if (page > 0) {
            inventory.setItem(previousSlot, this.items.previousItem(page));
        }

        if (entriesOnPage >= pageSize) {
            inventory.setItem(nextSlot, this.items.nextItem(page, page + 1));
        }

        if (back) {
            inventory.setItem(backSlot, this.items.backItem());
        }
    }

    private void clearInventory(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, null);
        }
    }

    private String punishContext(PunishmentMenuSession session) {
        if (session.selectedPunishType() == null) {
            return "Choose Type";
        }

        return session.selectedPunishType().name() + " Reasons";
    }

    private String historyContext(PunishmentMenuSession session) {
        if (session.historyStage() == PunishmentHistoryStage.CATEGORY) {
            return "Choose History Type";
        }

        if (session.historyStage() == PunishmentHistoryStage.STATUS) {
            return session.filter().label() + " Status";
        }

        return session.filter().label() + " / " + session.status().label();
    }
}
