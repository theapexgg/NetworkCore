package ir.naiolix.networkcore.configuration.settings.report;

public record ReportMessages(
    String reported,
    String cooldown,
    String reportBanned,
    String reportBanCreated,
    String reportBanRevoked,
    String reportBanNotActive,
    String playerNotFound,
    String loadFailed,
    String updateFailed,
    String statusUpdated,
    String helpReport,
    String helpReportBan,
    String helpUnreportBan
) {
}
