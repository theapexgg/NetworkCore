package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.UUID;

public record NetworkPlayerActivity(
    UUID uniqueId,
    String name,
    String lastKnownServer,
    Instant lastLogin,
    Instant lastLogout,
    boolean online
) {

    public NetworkPlayerActivity {
        if (uniqueId == null) {
            throw new IllegalArgumentException("uniqueId cannot be null");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }

        if (lastKnownServer == null) {
            throw new IllegalArgumentException("lastKnownServer cannot be null");
        }
    }
}
