package ir.naiolix.networkcore.common.payload;

public record FriendRequestPayload(
    PayloadKind kind,
    String requesterId,
    String requesterName,
    String recipientId,
    long timestamp
) {
}
