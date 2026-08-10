package ir.naiolix.networkcore.core.cores.report.model;

import java.util.UUID;

public record ReportTarget(
    UUID uniqueId,
    String name,
    String serverId
) {
}
