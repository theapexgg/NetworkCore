package ir.naiolix.networkcore.core.cores.friends.model;

import java.time.Instant;
import java.util.UUID;

public record FriendRecord(
    UUID firstId,
    String firstName,
    UUID secondId,
    String secondName,
    String status,
    Instant createdAt,
    Instant updatedAt
) {

    public String otherName(UUID viewerId) {
        return this.firstId.equals(viewerId) ? this.secondName : this.firstName;
    }

    public UUID otherId(UUID viewerId) {
        return this.firstId.equals(viewerId) ? this.secondId : this.firstId;
    }
}
