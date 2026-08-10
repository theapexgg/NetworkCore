package ir.naiolix.networkcore.configuration.settings.report;

public record ReportGuiSettings(
    String title,
    String statusTitle,
    String borderMaterial,
    String reportMaterial,
    String activeMaterial,
    String claimedMaterial,
    String archivedMaterial,
    String deletedMaterial,
    String backMaterial
) {
}
