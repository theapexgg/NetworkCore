package ir.naiolix.networkcore.configuration.settings.grant;

import java.time.Duration;
import java.util.List;

public record GrantPolicySettings(
    List<String> rankEntries,
    List<String> durationTemplates,
    List<String> reasonTemplates,
    String rankPermissionFormat,
    Duration defaultDuration,
    String defaultReason
) {
    public GrantPolicySettings {
        rankEntries = List.copyOf(rankEntries);
        durationTemplates = List.copyOf(durationTemplates);
        reasonTemplates = List.copyOf(reasonTemplates);
    }
}
