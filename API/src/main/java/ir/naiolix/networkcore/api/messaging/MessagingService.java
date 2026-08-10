package ir.naiolix.networkcore.api.messaging;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface MessagingService {

    CompletionStage<PrivateMessageResult> sendPrivateMessage(
        UUID senderId,
        String senderName,
        String targetName,
        String message
    );

    CompletionStage<Boolean> isIgnoring(UUID viewerId, UUID targetId);

    CompletionStage<Boolean> ignore(UUID viewerId, String viewerName, UUID targetId,
                                    String targetName);

    CompletionStage<Boolean> unignore(UUID viewerId, UUID targetId);

    CompletionStage<List<String>> ignoredNames(UUID viewerId);
}
