package ir.naiolix.networkcore.api.report;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableReportService implements ReportService {
    INSTANCE;

    @Override
    public CompletionStage<ReportRecord> create(
        UUID reporterId,
        String reporterName,
        UUID targetId,
        String targetName,
        String sourceServer,
        String reason
    ) {
        return failed();
    }

    @Override
    public CompletionStage<List<ReportRecord>> openReports(int limit, int skip) {
        return failed();
    }

    @Override
    public CompletionStage<Boolean> updateStatus(
        UUID reportId,
        ReportStatus status,
        UUID handlerId,
        String handlerName
    ) {
        return failed();
    }

    private <T> CompletionStage<T> failed() {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new IllegalStateException("Report service is unavailable."));
        return future;
    }
}
