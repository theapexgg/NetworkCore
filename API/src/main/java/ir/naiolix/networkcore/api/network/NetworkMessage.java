package ir.naiolix.networkcore.api.network;

import java.time.Instant;
import java.util.UUID;

public record NetworkMessage(
    UUID id,
    int protocolVersion,
    NetworkChannel channel,
    NetworkMessageType type,
    String sourceNode,
    String targetNode,
    Instant createdAt,
    String payload
) {

    public NetworkMessage {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }

        if (protocolVersion < 1) {
            throw new IllegalArgumentException("protocolVersion must be positive");
        }

        if (channel == null || type == null) {
            throw new IllegalArgumentException("channel and type cannot be null");
        }

        if (sourceNode == null || sourceNode.isBlank()) {
            throw new IllegalArgumentException("sourceNode cannot be blank");
        }

        if (targetNode == null) {
            throw new IllegalArgumentException("targetNode cannot be null");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt cannot be null");
        }

        if (payload == null) {
            throw new IllegalArgumentException("payload cannot be null");
        }
    }
}
