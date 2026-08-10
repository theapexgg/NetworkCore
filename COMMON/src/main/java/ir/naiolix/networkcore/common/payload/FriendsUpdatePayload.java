package ir.naiolix.networkcore.common.payload;

public record FriendsUpdatePayload(
    PayloadKind kind,
    String action,
    String playerId,
    String playerName,
    String targetId,
    String targetName,
    String result,
    long sentAt
) {

    public FriendsUpdatePayload {
        if (kind != PayloadKind.FRIENDS_UPDATE) {
            throw new IllegalArgumentException("kind must be FRIENDS_UPDATE");
        }
    }
}
