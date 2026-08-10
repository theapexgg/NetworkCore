package ir.naiolix.networkcore.configuration.settings.report;

public record ReportSettings(
    ReportCommandSettings commands,
    ReportPolicySettings policy,
    ReportGuiSettings gui,
    ReportMessages messages
) {
}
