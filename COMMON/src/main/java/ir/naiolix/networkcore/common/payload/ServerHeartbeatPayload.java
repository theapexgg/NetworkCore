package ir.naiolix.networkcore.common.payload;

public record ServerHeartbeatPayload(
    PayloadKind kind,
    String serverId,
    String displayName,
    String role,
    boolean publiclyVisible,
    int onlinePlayers,
    double tps,
    long timestamp,
    String origin
) {
}
