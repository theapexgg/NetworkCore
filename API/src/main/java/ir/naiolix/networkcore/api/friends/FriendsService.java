package ir.naiolix.networkcore.api.friends;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface FriendsService {

    CompletionStage<FriendCounts> counts(UUID playerId);

    CompletionStage<List<FriendEntry>> friends(UUID playerId);

    CompletionStage<List<FriendEntry>> onlineFriends(UUID playerId);

    CompletionStage<List<FriendEntry>> pending(UUID playerId);

    CompletionStage<FriendOperationResult> request(
        UUID requesterId,
        String requesterName,
        UUID recipientId,
        String recipientName
    );

    CompletionStage<FriendOperationResult> accept(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    );

    CompletionStage<FriendOperationResult> deny(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    );

    CompletionStage<FriendOperationResult> remove(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    );

    CompletionStage<Optional<FriendIdentity>> resolve(String name);

    record FriendIdentity(UUID uniqueId, String name) {
    }
}
