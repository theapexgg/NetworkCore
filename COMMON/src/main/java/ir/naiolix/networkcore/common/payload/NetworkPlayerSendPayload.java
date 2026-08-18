package ir.naiolix.networkcore.common.payload;

public record NetworkPlayerSendPayload(
    PayloadKind kind,
    String requestId,
    String sourceNode,
    String playerId,
    String playerName,
    String targetServerId,
    String issuerName,
    long timestamp
) {
}
