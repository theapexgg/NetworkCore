package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PunishmentMenuRenderer {

    private final PunishmentReasonRegistry reasonRegistry;
    private final PunishmentLadderRegistry ladderRegistry;
    private final PunishmentMenuItems items;

    public PunishmentMenuRenderer(
        PunishmentReasonRegistry reasonRegistry,
        PunishmentLadderRegistry ladderRegistry,
        PunishmentMenuItems items
    ) {
        this.reasonRegistry = reasonRegistry;
        this.ladderRegistry = ladderRegistry;
        this.items = items;
    }

    public void renderPunish(Player player, PunishmentMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        clearInventory(inventory);
        this.items.renderFrame(inventory);

        if (session.punishStage() == PunishmentPunishStage.CONFIRM) {
            renderConfirm(inventory, session);
            return;
        }

        if (session.punishStage() == PunishmentPunishStage.LADDER) {
            renderLadders(inventory, session);
            return;
        }

        renderHub(inventory, session);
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

    public List<PunishmentLadder> ladders(PunishmentType type) {
        return this.ladderRegistry.ladders(type);
    }

    private void renderHub(Inventory inventory, PunishmentMenuSession session) {
        inventory.setItem(
            PunishmentMenuLayout.INFO_SLOT,
            this.items.headerItem(session.target().name(), "Select an action below.")
        );
        inventory.setItem(PunishmentMenuLayout.BAN_SELECT_SLOT, this.items.hubBanItem());
        inventory.setItem(PunishmentMenuLayout.MUTE_SELECT_SLOT, this.items.hubMuteItem());
        inventory.setItem(PunishmentMenuLayout.BLACKLIST_SELECT_SLOT, this.items.hubBlacklistItem());
        inventory.setItem(PunishmentMenuLayout.KICK_SELECT_SLOT, this.items.hubKickItem());
        inventory.setItem(PunishmentMenuLayout.WARN_SELECT_SLOT, this.items.hubWarnItem());
        inventory.setItem(PunishmentMenuLayout.HISTORY_SELECT_SLOT, this.items.hubHistoryItem());

        ItemStack unban = this.items.revokeItem(PunishmentType.BAN, session.activeBan());
        ItemStack unmute = this.items.revokeItem(PunishmentType.MUTE, session.activeMute());
        ItemStack unblacklist = this.items.revokeItem(
            PunishmentType.BLACKLIST,
            session.activeBlacklist()
        );

        if (unban != null) {
            inventory.setItem(PunishmentMenuLayout.UNBAN_SLOT, unban);
        }

        if (unmute != null) {
            inventory.setItem(PunishmentMenuLayout.UNMUTE_SLOT, unmute);
        }

        if (unblacklist != null) {
            inventory.setItem(PunishmentMenuLayout.UNBLACKLIST_SLOT, unblacklist);
        }

        inventory.setItem(PunishmentMenuLayout.CLOSE_SLOT, this.items.hubCloseItem());
    }

    private void renderLadders(Inventory inventory, PunishmentMenuSession session) {
        PunishmentType type = session.selectedPunishType();
        inventory.setItem(
            PunishmentMenuLayout.INFO_SLOT,
            this.items.headerItem(
                session.target().name(),
                type == null ? "Choose a category." : type.name() + " categories."
            )
        );

        if (type == null) {
            return;
        }

        List<PunishmentLadder> ladders = this.ladderRegistry.ladders(type);
        int[] slots = PunishmentMenuLayout.LADDER_CONTENT_SLOTS;
        Map<Integer, String> categories = new LinkedHashMap<>();
        int start = session.page() * slots.length;

        for (int i = 0; i < slots.length; i++) {
            int index = start + i;

            if (index >= ladders.size()) {
                break;
            }

            PunishmentLadder ladder = ladders.get(index);
            PunishmentLadderChoice choice = this.ladderRegistry.next(
                type,
                ladder.category(),
                session.ladderHistory()
            );
            inventory.setItem(slots[i], this.items.ladderItem(ladder, choice));
            categories.put(slots[i], ladder.category());
        }

        session.slotCategories(categories);
        inventory.setItem(PunishmentMenuLayout.LADDER_BACK_SLOT, this.items.backItem());

        if (session.page() > 0) {
            inventory.setItem(
                PunishmentMenuLayout.PUNISH_PREVIOUS_SLOT,
                this.items.previousItem(session.page())
            );
        }

        if (start + slots.length < ladders.size()) {
            inventory.setItem(
                PunishmentMenuLayout.PUNISH_NEXT_SLOT,
                this.items.nextItem(session.page(), session.page() + 1)
            );
        }
    }

    private void renderConfirm(Inventory inventory, PunishmentMenuSession session) {
        PunishmentConfirmAction action = session.confirmAction();
        inventory.setItem(
            PunishmentMenuLayout.CONFIRM_INFO_SLOT,
            this.items.confirmInfoItem(action, session.target().name())
        );

        if (action != null && action.revoke()) {
            inventory.setItem(
                PunishmentMenuLayout.CONFIRM_REVOKE_SLOT,
                this.items.confirmRevokeItem()
            );
            inventory.setItem(
                PunishmentMenuLayout.CONFIRM_FALSE_REVOKE_SLOT,
                this.items.confirmFalseRevokeItem()
            );
        } else {
            inventory.setItem(
                PunishmentMenuLayout.CONFIRM_APPLY_SLOT,
                this.items.confirmApplyItem()
            );
        }

        inventory.setItem(PunishmentMenuLayout.CONFIRM_CANCEL_SLOT, this.items.confirmCancelItem());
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
            ? PunishmentMenuLayout.LADDER_CONTENT_SLOTS.length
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
