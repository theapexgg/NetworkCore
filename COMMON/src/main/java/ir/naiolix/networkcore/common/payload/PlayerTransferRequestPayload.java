package ir.naiolix.networkcore.common.payload;

public record PlayerTransferRequestPayload(
    PayloadKind kind,
    String playerId,
    String playerName,
    String targetServerId,
    String sourceServerId,
    boolean staffRequest,
    long timestamp
) {
}
