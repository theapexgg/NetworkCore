package ir.naiolix.networkcore.common.payload;

public record PrivateMessagePayload(
    PayloadKind kind,
    String messageId,
    String senderId,
    String senderName,
    String targetId,
    String targetName,
    String sourceServerId,
    String targetServerId,
    String message,
    long timestamp
) {
}
