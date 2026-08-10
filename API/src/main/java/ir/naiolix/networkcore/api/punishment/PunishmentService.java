package ir.naiolix.networkcore.api.punishment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface PunishmentService {

    CompletionStage<PunishmentResult> create(PunishmentCreateRequest request);

    CompletionStage<PunishmentResult> revoke(
        PunishmentType type,
        PunishmentTargetType targetType,
        String targetKey,
        UUID issuerId,
        String issuerName,
        String reason
    );

    CompletionStage<Boolean> hasActive(UUID targetId, PunishmentType type);

    CompletionStage<Optional<PunishmentRecord>> active(UUID targetId, PunishmentType type);

    CompletionStage<List<PunishmentRecord>> history(UUID targetId, int limit);

    /**
     * Updates the expiry of the active punishment of the given type.
     * Pass null expiresAt for permanent.
     */
    CompletionStage<PunishmentResult> updateExpiry(
        UUID targetId,
        PunishmentType type,
        java.time.Instant expiresAt,
        UUID issuerId,
        String issuerName,
        String reason
    );

    /**
     * Reduces remaining duration of an active timed punishment by reduceMs.
     * Permanent punishments are unchanged unless reduceToTemporaryExpiry is provided via updateExpiry.
     */
    CompletionStage<PunishmentResult> reduceDuration(
        UUID targetId,
        PunishmentType type,
        long reduceMs,
        UUID issuerId,
        String issuerName,
        String reason
    );
}
