package ir.naiolix.networkcore.api.server;

public record ServerIdentity(
    String nodeId,
    String displayName,
    ServerRole role,
    boolean publiclyVisible
) {

    public ServerIdentity {
        if (nodeId == null || nodeId.isBlank()) {
            throw new IllegalArgumentException("nodeId cannot be blank");
        }

        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("displayName cannot be blank");
        }

        if (role == null) {
            throw new IllegalArgumentException("role cannot be null");
        }
    }
}
