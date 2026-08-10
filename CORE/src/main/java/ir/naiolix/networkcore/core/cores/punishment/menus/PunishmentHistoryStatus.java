package ir.naiolix.networkcore.core.cores.punishment.menus;

public enum PunishmentHistoryStatus {
    ALL("All Records", null),
    ACTIVE("Active", Boolean.TRUE),
    PREVIOUS("Previous", Boolean.FALSE);

    private final String label;
    private final Boolean activeState;

    PunishmentHistoryStatus(String label, Boolean activeState) {
        this.label = label;
        this.activeState = activeState;
    }

    public String label() {
        return this.label;
    }

    public Boolean activeState() {
        return this.activeState;
    }
}
