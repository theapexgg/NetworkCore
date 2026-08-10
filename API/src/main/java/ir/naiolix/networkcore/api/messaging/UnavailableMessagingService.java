package ir.naiolix.networkcore.api.messaging;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableMessagingService implements MessagingService {
    INSTANCE;

    @Override
    public CompletionStage<PrivateMessageResult> sendPrivateMessage(
        UUID senderId,
        String senderName,
        String targetName,
        String message
    ) {
        return CompletableFuture.completedFuture(PrivateMessageResult.FAILED);
    }

    @Override
    public CompletionStage<Boolean> isIgnoring(UUID viewerId, UUID targetId) {
        return CompletableFuture.completedFuture(false);
    }

    @Override
    public CompletionStage<Boolean> ignore(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return CompletableFuture.completedFuture(false);
    }

    @Override
    public CompletionStage<Boolean> unignore(UUID viewerId, UUID targetId) {
        return CompletableFuture.completedFuture(false);
    }

    @Override
    public CompletionStage<List<String>> ignoredNames(UUID viewerId) {
        return CompletableFuture.completedFuture(List.of());
    }
}
