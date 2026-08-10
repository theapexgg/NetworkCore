package ir.naiolix.networkcore.core.cores.grant.menus;

import ir.naiolix.networkcore.core.cores.grant.model.GrantTarget;

public final class GrantMenuSession {

    private final GrantTarget target;
    private GrantMenuStage stage;
    private GrantRankOption selectedRank;
    private int page;

    public GrantMenuSession(GrantTarget target) {
        this.target = target;
        this.stage = GrantMenuStage.RANKS;
    }

    public GrantTarget target() {
        return this.target;
    }

    public GrantMenuStage stage() {
        return this.stage;
    }

    public GrantRankOption selectedRank() {
        return this.selectedRank;
    }

    public int page() {
        return this.page;
    }

    public void selectedRank(GrantRankOption selectedRank) {
        this.selectedRank = selectedRank;
        this.stage = GrantMenuStage.DURATIONS;
        this.page = 0;
    }

    public void backToRanks() {
        this.selectedRank = null;
        this.stage = GrantMenuStage.RANKS;
        this.page = 0;
    }

    public void nextPage(int totalEntries, int pageSize) {
        int lastPage = Math.max(0, Math.max(0, totalEntries - 1) / pageSize);
        this.page = Math.min(lastPage, this.page + 1);
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }
}
