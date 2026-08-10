package ir.naiolix.networkcore.core.cores.report.menus;

import ir.naiolix.networkcore.api.report.ReportRecord;
import ir.naiolix.networkcore.api.report.ReportStatus;

import java.util.ArrayList;
import java.util.List;

public final class ReportMenuSession {

    private int page;
    private ReportStatus status;
    private List<ReportRecord> records;

    public ReportMenuSession() {
        this.records = new ArrayList<>();
    }

    public int page() {
        return this.page;
    }

    public ReportStatus status() {
        return this.status;
    }

    public void status(ReportStatus status) {
        this.status = status;
        this.page = 0;
    }

    public boolean selectingStatus() {
        return this.status == null;
    }

    public void backToStatuses() {
        this.status = null;
        this.page = 0;
        this.records = List.of();
    }

    public void nextPage(int loaded, int pageSize) {
        if (loaded >= pageSize) {
            this.page++;
        }
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }

    public List<ReportRecord> records() {
        return this.records;
    }

    public void records(List<ReportRecord> records) {
        this.records = records == null ? List.of() : List.copyOf(records);
    }
}
