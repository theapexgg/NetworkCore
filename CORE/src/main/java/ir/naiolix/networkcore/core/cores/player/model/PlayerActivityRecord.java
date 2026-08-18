package ir.naiolix.networkcore.core.cores.player.model;

import java.time.Instant;
import java.util.UUID;

public record PlayerActivityRecord(
    UUID uniqueId,
    String name,
    String lastKnownServer,
    Instant lastLogin,
    Instant lastLogout,
    boolean online
) {
}
