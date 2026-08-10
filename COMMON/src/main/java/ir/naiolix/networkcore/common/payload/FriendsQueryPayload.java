package ir.naiolix.networkcore.common.payload;

public record FriendsQueryPayload(
    PayloadKind kind,
    String requestId,
    String op,
    String playerId,
    String playerName,
    String targetId,
    String targetName,
    long sentAt
) {

    public FriendsQueryPayload {
        if (kind != PayloadKind.FRIENDS_QUERY) {
            throw new IllegalArgumentException("kind must be FRIENDS_QUERY");
        }
    }
}
