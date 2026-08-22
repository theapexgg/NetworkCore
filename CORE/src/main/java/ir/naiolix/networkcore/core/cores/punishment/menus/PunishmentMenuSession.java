package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTarget;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PunishmentMenuSession {

    private final CommandTarget target;
    private final PunishmentMenuType type;
    private PunishmentHistoryFilter filter;
    private PunishmentHistoryStatus status;
    private PunishmentHistoryStage historyStage;
    private PunishmentPunishStage punishStage;
    private PunishmentType selectedPunishType;
    private PunishmentConfirmAction confirmAction;
    private List<PunishmentRecord> ladderHistory;
    private boolean activeBan;
    private boolean activeMute;
    private boolean activeBlacklist;
    private final Map<Integer, String> slotToCategory;
    private int page;

    public PunishmentMenuSession(CommandTarget target, PunishmentMenuType type) {
        this.target = target;
        this.type = type;
        this.filter = PunishmentHistoryFilter.ALL;
        this.status = PunishmentHistoryStatus.ALL;
        this.historyStage = PunishmentHistoryStage.CATEGORY;
        this.punishStage = PunishmentPunishStage.HUB;
        this.ladderHistory = List.of();
        this.slotToCategory = new HashMap<>();
    }

    public CommandTarget target() {
        return this.target;
    }

    public PunishmentMenuType type() {
        return this.type;
    }

    public PunishmentHistoryFilter filter() {
        return this.filter;
    }

    public PunishmentHistoryStatus status() {
        return this.status;
    }

    public PunishmentHistoryStage historyStage() {
        return this.historyStage;
    }

    public PunishmentPunishStage punishStage() {
        return this.punishStage;
    }

    public PunishmentType selectedPunishType() {
        return this.selectedPunishType;
    }

    public PunishmentConfirmAction confirmAction() {
        return this.confirmAction;
    }

    public List<PunishmentRecord> ladderHistory() {
        return this.ladderHistory;
    }

    public boolean activeBan() {
        return this.activeBan;
    }

    public boolean activeMute() {
        return this.activeMute;
    }

    public boolean activeBlacklist() {
        return this.activeBlacklist;
    }

    public Map<Integer, String> slotToCategory() {
        return this.slotToCategory;
    }

    public int page() {
        return this.page;
    }

    public void filter(PunishmentHistoryFilter filter) {
        this.filter = filter;
        this.historyStage = PunishmentHistoryStage.STATUS;
        this.page = 0;
    }

    public void status(PunishmentHistoryStatus status) {
        this.status = status;
        this.historyStage = PunishmentHistoryStage.RECORDS;
        this.page = 0;
    }

    public void historyStage(PunishmentHistoryStage historyStage) {
        this.historyStage = historyStage;
        this.page = 0;
    }

    public void punishStage(PunishmentPunishStage punishStage) {
        this.punishStage = punishStage;
        this.page = 0;
    }

    public void selectedPunishType(PunishmentType selectedPunishType) {
        this.selectedPunishType = selectedPunishType;
        this.page = 0;
        this.slotToCategory.clear();
    }

    public void confirmAction(PunishmentConfirmAction confirmAction) {
        this.confirmAction = confirmAction;
    }

    public void ladderHistory(List<PunishmentRecord> ladderHistory) {
        this.ladderHistory = ladderHistory == null ? List.of() : List.copyOf(ladderHistory);
    }

    public void active(PunishmentType type, boolean active) {
        if (type == PunishmentType.BAN) {
            this.activeBan = active;
            return;
        }

        if (type == PunishmentType.MUTE) {
            this.activeMute = active;
            return;
        }

        if (type == PunishmentType.BLACKLIST) {
            this.activeBlacklist = active;
        }
    }

    public void slotCategories(Map<Integer, String> categories) {
        this.slotToCategory.clear();
        this.slotToCategory.putAll(categories);
    }

    public void nextPage(int totalEntries, int pageSize) {
        int lastPage = Math.max(0, (Math.max(0, totalEntries - 1)) / pageSize);
        this.page = Math.min(lastPage, this.page + 1);
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }
}
