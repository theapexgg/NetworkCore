package ir.naiolix.networkcore.api.grant;

import java.time.Instant;
import java.util.UUID;

public record GrantRequest(
    UUID targetId,
    String targetName,
    UUID issuerId,
    String issuerName,
    String groupName,
    Instant expiresAt,
    String reason,
    String sourceServer
) {
}
