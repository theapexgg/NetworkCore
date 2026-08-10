package ir.naiolix.networkcore.common.payload;

public record StaffMessagePayload(
    PayloadKind kind,
    String messageId,
    String senderId,
    String senderName,
    String sourceServerId,
    String prefix,
    String suffix,
    String message,
    long timestamp
) {
}
