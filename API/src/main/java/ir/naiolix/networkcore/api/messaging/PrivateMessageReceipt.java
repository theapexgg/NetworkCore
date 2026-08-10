package ir.naiolix.networkcore.api.messaging;

import java.time.Instant;
import java.util.UUID;

public record PrivateMessageReceipt(
    UUID messageId,
    UUID senderId,
    String senderName,
    UUID targetId,
    String targetName,
    String sourceServer,
    String targetServer,
    Instant sentAt
) {

    public PrivateMessageReceipt {
        if (messageId == null || senderId == null || targetId == null) {
            throw new IllegalArgumentException("message and player ids cannot be null");
        }

        if (senderName == null || senderName.isBlank()) {
            throw new IllegalArgumentException("sender name cannot be blank");
        }

        if (targetName == null || targetName.isBlank()) {
            throw new IllegalArgumentException("target name cannot be blank");
        }

        if (sourceServer == null || targetServer == null) {
            throw new IllegalArgumentException("server ids cannot be null");
        }

        if (sentAt == null) {
            throw new IllegalArgumentException("sentAt cannot be null");
        }
    }
}
