package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.UUID;

public record NetworkPlayerSnapshot(
    UUID uniqueId,
    String name,
    String serverId,
    NetworkPlayerStatus status,
    Instant updatedAt
) {

    public NetworkPlayerSnapshot {
        if (uniqueId == null) {
            throw new IllegalArgumentException("uniqueId cannot be null");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }

        if (serverId == null) {
            throw new IllegalArgumentException("serverId cannot be null");
        }

        if (status == null) {
            throw new IllegalArgumentException("status cannot be null");
        }

        if (updatedAt == null) {
            throw new IllegalArgumentException("updatedAt cannot be null");
        }
    }
}
