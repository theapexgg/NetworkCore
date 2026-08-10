package ir.naiolix.networkcore.configuration.settings.travel;

import java.time.Duration;
import java.util.Objects;

public record TravelPolicySettings(
    int defaultHomeLimit,
    Duration teleportDelay,
    boolean cancelOnMove,
    String homeLimitBypassPermission
) {

    public TravelPolicySettings {
        if (defaultHomeLimit < 0) {
            throw new IllegalArgumentException("defaultHomeLimit cannot be negative");
        }

        Objects.requireNonNull(teleportDelay, "teleportDelay");
        Objects.requireNonNull(homeLimitBypassPermission, "homeLimitBypassPermission");
    }
}
