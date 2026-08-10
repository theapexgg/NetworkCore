package ir.naiolix.networkcore.configuration.settings.report;

import java.time.Duration;

public record ReportPolicySettings(
    Duration reportCooldown,
    Duration guiMessageFrequency,
    int pageSize,
    boolean notifyStaff
) {
}
