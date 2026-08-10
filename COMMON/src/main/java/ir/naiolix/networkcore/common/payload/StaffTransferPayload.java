package ir.naiolix.networkcore.common.payload;

public record StaffTransferPayload(
    PayloadKind kind,
    String playerId,
    String playerName,
    String fromServerId,
    String toServerId,
    long timestamp
) {
}
