package ir.naiolix.networkcore.api.report;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface ReportService {

    CompletionStage<ReportRecord> create(
        UUID reporterId,
        String reporterName,
        UUID targetId,
        String targetName,
        String sourceServer,
        String reason
    );

    CompletionStage<List<ReportRecord>> openReports(int limit, int skip);

    CompletionStage<Boolean> updateStatus(
        UUID reportId,
        ReportStatus status,
        UUID handlerId,
        String handlerName
    );
}
