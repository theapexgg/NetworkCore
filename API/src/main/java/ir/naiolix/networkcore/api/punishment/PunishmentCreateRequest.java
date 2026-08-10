package ir.naiolix.networkcore.api.punishment;

import java.time.Instant;
import java.util.UUID;

public record PunishmentCreateRequest(
    PunishmentType type,
    PunishmentTargetType targetType,
    UUID targetId,
    String targetName,
    String targetKey,
    UUID issuerId,
    String issuerName,
    String reason,
    String evidence,
    String sourceServer,
    Instant expiresAt,
    Long originalDurationMs,
    boolean countsTowardLadder
) {

    public PunishmentCreateRequest(
        PunishmentType type,
        PunishmentTargetType targetType,
        UUID targetId,
        String targetName,
        String targetKey,
        UUID issuerId,
        String issuerName,
        String reason,
        String evidence,
        String sourceServer,
        Instant expiresAt
    ) {
        this(
            type,
            targetType,
            targetId,
            targetName,
            targetKey,
            issuerId,
            issuerName,
            reason,
            evidence,
            sourceServer,
            expiresAt,
            null,
            true
        );
    }

    public PunishmentCreateRequest {
        if (type == null || targetType == null) {
            throw new IllegalArgumentException("type and target type cannot be null");
        }

        if (targetKey == null || targetKey.isBlank()) {
            throw new IllegalArgumentException("target key cannot be blank");
        }

        if (issuerName == null || issuerName.isBlank()) {
            throw new IllegalArgumentException("issuer name cannot be blank");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason cannot be blank");
        }

        if (sourceServer == null || sourceServer.isBlank()) {
            throw new IllegalArgumentException("source server cannot be blank");
        }
    }
}
