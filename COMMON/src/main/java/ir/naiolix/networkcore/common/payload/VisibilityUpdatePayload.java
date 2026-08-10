package ir.naiolix.networkcore.common.payload;

public record VisibilityUpdatePayload(
    PayloadKind kind,
    String playerId,
    String playerName,
    String serverId,
    boolean vanished,
    boolean disguised,
    String disguiseName,
    String disguiseRank,
    String disguisePrefix,
    String disguiseSuffix,
    long timestamp
) {

    public VisibilityUpdatePayload {
        if (kind != PayloadKind.VISIBILITY_UPDATE) {
            throw new IllegalArgumentException("kind must be VISIBILITY_UPDATE");
        }
    }
}
