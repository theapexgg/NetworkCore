package ir.naiolix.networkcore.core.cores.grant.menus;

import java.time.Duration;
import java.util.List;

public record GrantRankOption(
    String groupName,
    String displayName,
    List<Duration> durations,
    String defaultReason,
    String permission
) {
}
