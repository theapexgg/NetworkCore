package ir.naiolix.networkcore.api.friends;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableFriendsService implements FriendsService {
    INSTANCE;

    @Override
    public CompletionStage<FriendCounts> counts(UUID playerId) {
        return CompletableFuture.completedFuture(new FriendCounts(0, 0, 0));
    }

    @Override
    public CompletionStage<List<FriendEntry>> friends(UUID playerId) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<List<FriendEntry>> onlineFriends(UUID playerId) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<List<FriendEntry>> pending(UUID playerId) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<FriendOperationResult> request(
        UUID requesterId,
        String requesterName,
        UUID recipientId,
        String recipientName
    ) {
        return CompletableFuture.completedFuture(FriendOperationResult.FAILED);
    }

    @Override
    public CompletionStage<FriendOperationResult> accept(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return CompletableFuture.completedFuture(FriendOperationResult.FAILED);
    }

    @Override
    public CompletionStage<FriendOperationResult> deny(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return CompletableFuture.completedFuture(FriendOperationResult.FAILED);
    }

    @Override
    public CompletionStage<FriendOperationResult> remove(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return CompletableFuture.completedFuture(FriendOperationResult.FAILED);
    }

    @Override
    public CompletionStage<Optional<FriendIdentity>> resolve(String name) {
        return CompletableFuture.completedFuture(Optional.empty());
    }
}
