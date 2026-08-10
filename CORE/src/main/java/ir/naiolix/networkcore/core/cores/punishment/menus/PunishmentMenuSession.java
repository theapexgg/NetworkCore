package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTarget;

public final class PunishmentMenuSession {

    private final CommandTarget target;
    private final PunishmentMenuType type;
    private PunishmentHistoryFilter filter;
    private PunishmentHistoryStatus status;
    private PunishmentHistoryStage historyStage;
    private PunishmentType selectedPunishType;
    private int page;

    public PunishmentMenuSession(CommandTarget target, PunishmentMenuType type) {
        this.target = target;
        this.type = type;
        this.filter = PunishmentHistoryFilter.ALL;
        this.status = PunishmentHistoryStatus.ALL;
        this.historyStage = PunishmentHistoryStage.CATEGORY;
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

    public PunishmentType selectedPunishType() {
        return this.selectedPunishType;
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

    public void selectedPunishType(PunishmentType selectedPunishType) {
        this.selectedPunishType = selectedPunishType;
        this.page = 0;
    }

    public void nextPage(int totalEntries, int pageSize) {
        int lastPage = Math.max(0, (Math.max(0, totalEntries - 1)) / pageSize);
        this.page = Math.min(lastPage, this.page + 1);
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }
}
