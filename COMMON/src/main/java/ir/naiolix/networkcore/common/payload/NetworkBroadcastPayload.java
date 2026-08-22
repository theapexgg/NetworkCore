package ir.naiolix.networkcore.common.payload;

public record NetworkBroadcastPayload(
    PayloadKind kind,
    String message,
    String senderName,
    String sourceServerId,
    long timestamp,
    boolean raw
) {
}
