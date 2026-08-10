package ir.naiolix.networkcore.velocity.configuration.settings;

import java.time.Duration;
import java.util.List;

public record VelocityServerNotifySettings(
    boolean enabled,
    List<String> receivePermissions,
    Duration pingInterval,
    boolean pingWatcher,
    boolean notifyInitialState
) {

    public VelocityServerNotifySettings {
        receivePermissions = List.copyOf(receivePermissions);

        if (pingInterval.isNegative() || pingInterval.isZero()) {
            throw new IllegalArgumentException("Server notify ping interval must be positive.");
        }
    }
}
