package ir.naiolix.networkcore.common.payload;

public record ChatMessagePayload(
    PayloadKind kind,
    String messageId,
    String senderId,
    String senderName,
    String sourceServerId,
    String prefix,
    String suffix,
    String message,
    long timestamp,
    int profileLevel,
    String chatColor,
    String tag
) {
}
