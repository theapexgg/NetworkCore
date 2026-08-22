package ir.naiolix.networkcore.api.punishment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailablePunishmentService implements PunishmentService {
    INSTANCE;

    @Override
    public CompletionStage<PunishmentResult> create(PunishmentCreateRequest request) {
        return CompletableFuture.completedFuture(PunishmentResult.FAILED);
    }

    @Override
    public CompletionStage<PunishmentResult> revoke(
        PunishmentType type,
        PunishmentTargetType targetType,
        String targetKey,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return CompletableFuture.completedFuture(PunishmentResult.FAILED);
    }

    @Override
    public CompletionStage<Boolean> hasActive(UUID targetId, PunishmentType type) {
        return CompletableFuture.completedFuture(false);
    }

    @Override
    public CompletionStage<Optional<PunishmentRecord>> active(UUID targetId, PunishmentType type) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<List<PunishmentRecord>> history(UUID targetId, int limit) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<List<PunishmentRecord>> staffHistory(UUID issuerId, int limit) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<List<PunishmentRecord>> listActive(PunishmentType type, int limit) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletionStage<PunishmentResult> updateExpiry(
        UUID targetId,
        PunishmentType type,
        Instant expiresAt,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return CompletableFuture.completedFuture(PunishmentResult.FAILED);
    }

    @Override
    public CompletionStage<PunishmentResult> reduceDuration(
        UUID targetId,
        PunishmentType type,
        long reduceMs,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return CompletableFuture.completedFuture(PunishmentResult.FAILED);
    }
}
