package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.server.ServerIdentity;

public record RedisBusSettings(
    String redisUri,
    String namespace,
    String securitySecret,
    int protocolVersion,
    ServerIdentity localIdentity,
    RedisBusTuning tuning
) {

    public RedisBusSettings {
        if (redisUri == null || redisUri.isBlank()) {
            throw new IllegalArgumentException("redisUri cannot be blank");
        }

        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("namespace cannot be blank");
        }

        if (securitySecret == null || securitySecret.length() < 16) {
            throw new IllegalArgumentException(
                "securitySecret must contain at least 16 characters"
            );
        }

        if (protocolVersion < 1) {
            throw new IllegalArgumentException("protocolVersion must be positive");
        }

        if (localIdentity == null || tuning == null) {
            throw new IllegalArgumentException("identity and tuning cannot be null");
        }
    }
}
