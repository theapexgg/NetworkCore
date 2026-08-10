package ir.naiolix.networkcore.core.cores.messaging.model;

import java.time.Instant;
import java.util.UUID;

public record ReplyTarget(UUID uniqueId, String name, String serverId, Instant updatedAt) {
}
