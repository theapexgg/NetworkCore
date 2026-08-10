package ir.naiolix.networkcore.api.friends;

import java.util.UUID;

public record FriendEntry(
    UUID uniqueId,
    String name,
    String status,
    boolean online,
    String serverId
) {
}
