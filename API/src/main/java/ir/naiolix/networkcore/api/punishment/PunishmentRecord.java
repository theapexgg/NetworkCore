package ir.naiolix.networkcore.api.punishment;

import java.time.Instant;
import java.util.UUID;

public record PunishmentRecord(
    UUID id,
    PunishmentType type,
    PunishmentTargetType targetType,
    UUID targetId,
    String targetName,
    UUID issuerId,
    String issuerName,
    String reason,
    String evidence,
    String sourceServer,
    Instant createdAt,
    Instant expiresAt,
    boolean active,
    UUID revokedBy,
    String revokeReason,
    Instant revokedAt,
    Long originalDurationMs,
    boolean countsTowardLadder
) {

    public PunishmentRecord(
        UUID id,
        PunishmentType type,
        PunishmentTargetType targetType,
        UUID targetId,
        String targetName,
        UUID issuerId,
        String issuerName,
        String reason,
        String evidence,
        String sourceServer,
        Instant createdAt,
        Instant expiresAt,
        boolean active,
        UUID revokedBy,
        String revokeReason,
        Instant revokedAt
    ) {
        this(
            id,
            type,
            targetType,
            targetId,
            targetName,
            issuerId,
            issuerName,
            reason,
            evidence,
            sourceServer,
            createdAt,
            expiresAt,
            active,
            revokedBy,
            revokeReason,
            revokedAt,
            null,
            true
        );
    }

    public PunishmentRecord {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }

        if (type == null || targetType == null) {
            throw new IllegalArgumentException("type and targetType cannot be null");
        }

        if (issuerName == null || issuerName.isBlank()) {
            throw new IllegalArgumentException("issuerName cannot be blank");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason cannot be blank");
        }

        if (sourceServer == null || sourceServer.isBlank()) {
            throw new IllegalArgumentException("sourceServer cannot be blank");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt cannot be null");
        }
    }

    public boolean permanent() {
        return this.expiresAt == null;
    }
}
