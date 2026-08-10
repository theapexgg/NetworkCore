package ir.naiolix.networkcore.core.cores.travel.model;

import java.time.Instant;
import java.util.UUID;

public record WarpRecord(
    String name,
    UUID creatorId,
    String creatorName,
    StoredLocation location,
    Instant createdAt,
    Instant updatedAt
) {
}
