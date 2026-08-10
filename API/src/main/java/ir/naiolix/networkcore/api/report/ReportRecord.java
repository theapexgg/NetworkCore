package ir.naiolix.networkcore.api.report;

import java.time.Instant;
import java.util.UUID;

public record ReportRecord(
    UUID id,
    UUID reporterId,
    String reporterName,
    UUID targetId,
    String targetName,
    String sourceServer,
    String reason,
    ReportStatus status,
    UUID handlerId,
    String handlerName,
    Instant createdAt,
    Instant updatedAt
) {
}
