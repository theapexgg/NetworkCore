package ir.naiolix.networkcore.core.cores.mod.menus;

import ir.naiolix.networkcore.core.cores.mod.model.StaffModeAction;

public final class ModTargetMenuSession {

    private final StaffModeAction action;
    private int page;

    public ModTargetMenuSession(StaffModeAction action) {
        this.action = action;
    }

    public StaffModeAction action() {
        return this.action;
    }

    public int page() {
        return this.page;
    }

    public void nextPage(int loaded, int pageSize) {
        if (loaded >= pageSize) {
            this.page++;
        }
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }
}
