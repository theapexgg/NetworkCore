package ir.naiolix.networkcore.common.payload;

public record ReportUpdatePayload(
    PayloadKind kind,
    String reportId,
    String reporterId,
    String reporterName,
    String targetId,
    String targetName,
    String sourceServer,
    String reason,
    String status,
    long timestamp
) {

    public ReportUpdatePayload {
        if (kind != PayloadKind.REPORT_UPDATE) {
            throw new IllegalArgumentException("kind must be REPORT_UPDATE");
        }
    }
}
