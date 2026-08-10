package ir.naiolix.networkcore.configuration.settings.report;

import java.util.List;

public record ReportCommandSettings(
    List<String> reportAliases,
    List<String> reportsAliases,
    List<String> reportBanAliases,
    List<String> unreportBanAliases,
    String reportPermission,
    String reportsPermission,
    String reportBanPermission,
    String unreportBanPermission
) {
    public ReportCommandSettings {
        reportAliases = List.copyOf(reportAliases);
        reportsAliases = List.copyOf(reportsAliases);
        reportBanAliases = List.copyOf(reportBanAliases);
        unreportBanAliases = List.copyOf(unreportBanAliases);
    }
}
