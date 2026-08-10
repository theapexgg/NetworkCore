package ir.naiolix.networkcore.core.cores.punishment.model;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;

import java.time.Instant;
import java.util.UUID;

public record ActivePunishment(
    UUID id,
    PunishmentType type,
    String targetKey,
    UUID targetId,
    String targetName,
    String reason,
    Instant createdAt,
    Instant expiresAt
) {

    public ActivePunishment {
        if (id == null || type == null) {
            throw new IllegalArgumentException("id and type cannot be null");
        }

        if (targetKey == null || targetKey.isBlank()) {
            throw new IllegalArgumentException("target key cannot be blank");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason cannot be blank");
        }
    }

    public static ActivePunishment from(PunishmentRecord record, String targetKey) {
        return new ActivePunishment(
            record.id(),
            record.type(),
            targetKey,
            record.targetId(),
            record.targetName(),
            record.reason(),
            record.createdAt(),
            record.expiresAt()
        );
    }

    public boolean expired(Instant now) {
        return this.expiresAt != null && !this.expiresAt.isAfter(now);
    }
}
