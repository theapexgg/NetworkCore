package ir.naiolix.networkcore.common.payload;

public record ServerLifecyclePayload(
    PayloadKind kind,
    String serverId,
    String displayName,
    String status,
    String source,
    long timestamp
) {

    public ServerLifecyclePayload {
        if (kind != PayloadKind.SERVER_LIFECYCLE) {
            throw new IllegalArgumentException("kind must be SERVER_LIFECYCLE");
        }
    }
}
