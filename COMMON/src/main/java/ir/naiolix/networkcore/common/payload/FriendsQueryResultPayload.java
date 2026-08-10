package ir.naiolix.networkcore.common.payload;

import java.util.List;

public record FriendsQueryResultPayload(
    PayloadKind kind,
    String requestId,
    String op,
    String playerId,
    boolean success,
    String error,
    int total,
    int online,
    int pending,
    List<FriendEntryDto> entries,
    long sentAt
) {

    public FriendsQueryResultPayload {
        if (kind != PayloadKind.FRIENDS_QUERY_RESULT) {
            throw new IllegalArgumentException("kind must be FRIENDS_QUERY_RESULT");
        }
        if (entries == null) {
            entries = List.of();
        }
    }

    public record FriendEntryDto(
        String uniqueId,
        String name,
        String status,
        boolean online,
        String serverId
    ) {
    }
}
