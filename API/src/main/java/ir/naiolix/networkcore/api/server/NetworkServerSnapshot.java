package ir.naiolix.networkcore.api.server;

import java.time.Instant;

public record NetworkServerSnapshot(
    String serverId,
    String displayName,
    ServerRole role,
    boolean publiclyVisible,
    int onlinePlayers,
    double tps,
    NetworkServerStatus status,
    Instant lastHeartbeat
) {

    public NetworkServerSnapshot {
        if (serverId == null || serverId.isBlank()) {
            throw new IllegalArgumentException("serverId cannot be blank");
        }

        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("displayName cannot be blank");
        }

        if (role == null || status == null) {
            throw new IllegalArgumentException("role and status cannot be null");
        }

        if (onlinePlayers < 0) {
            throw new IllegalArgumentException("onlinePlayers cannot be negative");
        }
    }
}
