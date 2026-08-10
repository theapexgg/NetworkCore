package ir.naiolix.networkcore.common.payload;

public record PlayerPresencePayload(
    PayloadKind kind,
    String playerId,
    String playerName,
    String serverId,
    long timestamp
) {
}
