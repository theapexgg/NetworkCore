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

    CompletionStage<List<PunishmentRecord>> staffHistory(UUID issuerId, int limit);

    CompletionStage<List<PunishmentRecord>> listActive(PunishmentType type, int limit);

    CompletionStage<PunishmentResult> updateExpiry(
        UUID targetId,
        PunishmentType type,
        Instant expiresAt,
        UUID issuerId,
        String issuerName,
        String reason
    );

    CompletionStage<PunishmentResult> reduceDuration(
        UUID targetId,
        PunishmentType type,
        long reduceMs,
        UUID issuerId,
        String issuerName,
        String reason
    );
}
