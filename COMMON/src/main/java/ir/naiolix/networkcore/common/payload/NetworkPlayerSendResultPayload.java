package ir.naiolix.networkcore.common.payload;

public record NetworkPlayerSendResultPayload(
    PayloadKind kind,
    String requestId,
    boolean success,
    String reason,
    String playerId,
    String playerName,
    String targetServerId,
    long timestamp
) {
}
