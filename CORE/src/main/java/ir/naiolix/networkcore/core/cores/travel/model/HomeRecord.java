package ir.naiolix.networkcore.core.cores.travel.model;

import java.time.Instant;
import java.util.UUID;

public record HomeRecord(
    UUID ownerId,
    String ownerName,
    String name,
    StoredLocation location,
    Instant createdAt,
    Instant updatedAt
) {
}
