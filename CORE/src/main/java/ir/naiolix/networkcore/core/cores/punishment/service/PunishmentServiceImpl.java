package ir.naiolix.networkcore.core.cores.punishment.service;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.punishment.PunishmentCreateRequest;
import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentResult;
import ir.naiolix.networkcore.api.punishment.PunishmentService;
import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PunishmentUpdatePayload;
import ir.naiolix.networkcore.common.punishment.BlacklistRedisStore;
import ir.naiolix.networkcore.core.cores.punishment.cache.ActivePunishmentCache;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import ir.naiolix.networkcore.core.cores.punishment.repository.PunishmentRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class PunishmentServiceImpl implements PunishmentService {

    private final NetworkService networkService;
    private final PunishmentRepository repository;
    private final ActivePunishmentCache cache;
    private final LocalPunishmentEnforcementService enforcement;
    private final BlacklistRedisStore blacklistStore;
    private NetworkSubscription subscription;

    public PunishmentServiceImpl(
        NetworkService networkService,
        PunishmentRepository repository,
        ActivePunishmentCache cache,
        LocalPunishmentEnforcementService enforcement,
        BlacklistRedisStore blacklistStore
    ) {
        this.networkService = networkService;
        this.repository = repository;
        this.cache = cache;
        this.enforcement = enforcement;
        this.blacklistStore = blacklistStore;
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.PUNISHMENT,
            this::handleNetworkMessage
        );
        this.repository.activePunishments().thenAccept(active -> {
            this.cache.replaceAll(active);
            rebuildBlacklistIndex(active);
        });
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        if (this.blacklistStore != null) {
            this.blacklistStore.close();
        }
    }

    @Override
    public CompletionStage<PunishmentResult> create(PunishmentCreateRequest request) {
        if (!requiresActiveUniqueness(request.type())) {
            return createNew(request);
        }

        return this.repository.active(request.targetKey(), request.type())
            .thenCompose(existing -> existing.isPresent()
                ? completed(PunishmentResult.ALREADY_ACTIVE)
                : createNew(request));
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
        return this.repository.revoke(targetKey, type, issuerId, issuerName, reason)
            .thenCompose(changed -> {
                if (!changed) {
                    return completed(PunishmentResult.NOT_ACTIVE);
                }

                this.cache.remove(targetKey, type);
                syncBlacklistRevoke(type, targetType, targetKey);
                return publishRevoked(type, targetType, targetKey, issuerId, issuerName, reason)
                    .thenCompose(result -> refreshCache().thenApply(ignored -> result));
            });
    }

    @Override
    public CompletionStage<Boolean> hasActive(UUID targetId, PunishmentType type) {
        return CompletableFuture.completedFuture(this.cache.active(targetId, type).isPresent());
    }

    @Override
    public CompletionStage<Optional<PunishmentRecord>> active(UUID targetId, PunishmentType type) {
        return this.repository.active("player:" + targetId, type);
    }

    @Override
    public CompletionStage<List<PunishmentRecord>> history(UUID targetId, int limit) {
        return this.repository.history(targetId, limit);
    }

    @Override
    public CompletionStage<PunishmentResult> updateExpiry(
        UUID targetId,
        PunishmentType type,
        java.time.Instant expiresAt,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        String targetKey = "player:" + targetId;
        return this.repository.updateExpiry(targetKey, type, expiresAt).thenCompose(updated -> {
            if (updated.isEmpty()) {
                return completed(PunishmentResult.NOT_ACTIVE);
            }
            PunishmentRecord record = updated.get();
            this.cache.put(ActivePunishment.from(record, targetKey));
            return publishCreated(record, targetKey).thenApply(ignored -> PunishmentResult.CREATED);
        });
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
        if (reduceMs <= 0L) {
            return completed(PunishmentResult.INVALID_DURATION);
        }
        return active(targetId, type).thenCompose(optional -> {
            if (optional.isEmpty()) {
                return completed(PunishmentResult.NOT_ACTIVE);
            }
            PunishmentRecord record = optional.get();
            if (record.expiresAt() == null) {
                return completed(PunishmentResult.INVALID_DURATION);
            }
            java.time.Instant next = record.expiresAt().minusMillis(reduceMs);
            if (!next.isAfter(java.time.Instant.now())) {
                return revoke(
                    type,
                    record.targetType(),
                    "player:" + targetId,
                    issuerId,
                    issuerName,
                    reason == null || reason.isBlank() ? "Duration served" : reason
                );
            }
            return updateExpiry(targetId, type, next, issuerId, issuerName, reason);
        });
    }

    public Optional<ActivePunishment> activePlayer(UUID targetId, PunishmentType type) {
        return this.cache.active(targetId, type);
    }

    public Optional<ActivePunishment> activeTarget(String targetKey, PunishmentType type) {
        return this.cache.active(targetKey, type);
    }

    public CompletionStage<List<PunishmentRecord>> history(
        UUID targetId,
        Set<PunishmentType> types,
        int limit,
        int skip
    ) {
        return this.repository.history(targetId, types, limit, skip);
    }

    public CompletionStage<List<PunishmentRecord>> history(
        UUID targetId,
        Set<PunishmentType> types,
        Boolean active,
        int limit,
        int skip
    ) {
        return this.repository.history(targetId, types, active, limit, skip);
    }

    public CompletionStage<List<PunishmentRecord>> staffHistory(
        UUID issuerId,
        Set<PunishmentType> types,
        int limit,
        int skip
    ) {
        return this.repository.staffHistory(issuerId, types, limit, skip);
    }

    public CompletionStage<List<PunishmentRecord>> staffHistory(
        UUID issuerId,
        Set<PunishmentType> types,
        Boolean active,
        int limit,
        int skip
    ) {
        return this.repository.staffHistory(issuerId, types, active, limit, skip);
    }

    private CompletionStage<Void> refreshCache() {
        return this.repository.activePunishments().thenAccept(this.cache::replaceAll);
    }

    private boolean requiresActiveUniqueness(PunishmentType type) {
        return switch (type) {
            case BAN, MUTE, BLACKLIST -> true;
            case WARN, KICK -> false;
        };
    }

    private CompletionStage<PunishmentResult> createNew(PunishmentCreateRequest request) {
        return this.repository.create(request).thenCompose(record -> {
            ActivePunishment active = ActivePunishment.from(record, request.targetKey());

            if (record.active()) {
                this.cache.put(active);
            }

            this.enforcement.enforceCreated(active);
            syncBlacklistCreate(record, request.targetKey());
            return publishCreated(record, request.targetKey());
        });
    }

    private CompletionStage<PunishmentResult> publishCreated(
        PunishmentRecord record,
        String targetKey
    ) {
        PunishmentUpdatePayload payload = payload(record, targetKey, "created");

        return this.networkService.publish(
            NetworkChannel.PUNISHMENT,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(this::toResult);
    }

    private CompletionStage<PunishmentResult> publishRevoked(
        PunishmentType type,
        PunishmentTargetType targetType,
        String targetKey,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        PunishmentUpdatePayload payload = new PunishmentUpdatePayload(
            PayloadKind.PUNISHMENT_UPDATE,
            UUID.randomUUID().toString(),
            "revoked",
            type.name(),
            targetType.name(),
            targetKey,
            null,
            null,
            issuerId == null ? null : issuerId.toString(),
            issuerName,
            reason,
            this.networkService.localServer().nodeId(),
            java.time.Instant.now().toString(),
            null,
            false,
            System.currentTimeMillis()
        );

        return this.networkService.publish(
            NetworkChannel.PUNISHMENT,
            NetworkMessageType.INVALIDATION,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(this::toRevokeResult);
    }

    private void handleNetworkMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.PUNISHMENT_UPDATE) {
            return;
        }

        PayloadCodec.decode(message.payload(), PunishmentUpdatePayload.class)
            .ifPresent(this::handleUpdate);
    }

    private void handleUpdate(PunishmentUpdatePayload payload) {
        PunishmentType type = PunishmentType.valueOf(payload.type());

        if ("revoked".equalsIgnoreCase(payload.action())) {
            this.cache.remove(payload.targetKey(), type);
            if (type == PunishmentType.BLACKLIST) {
                syncBlacklistRevoke(
                    type,
                    PunishmentTargetType.valueOf(payload.targetType()),
                    payload.targetKey()
                );
            }
            refreshCache();
            return;
        }

        ActivePunishment active = new ActivePunishment(
            UUID.fromString(payload.punishmentId()),
            type,
            payload.targetKey(),
            uuid(payload.targetId()),
            payload.targetName(),
            payload.reason(),
            java.time.Instant.parse(payload.createdAt()),
            instant(payload.expiresAt())
        );
        if (!payload.active() || alreadyCached(active)) {
            return;
        }

        this.cache.put(active);
        if (type == PunishmentType.BLACKLIST) {
            if (payload.targetKey() != null && payload.targetKey().startsWith("ip:")) {
                if (this.blacklistStore != null) {
                    this.blacklistStore.putIpHash(payload.targetKey(), active.expiresAt());
                }
            } else if (active.targetId() != null && this.blacklistStore != null) {
                this.blacklistStore.putPlayer(active.targetId(), active.expiresAt());
            }
        }
        this.enforcement.enforceCreated(active);
    }

    private void rebuildBlacklistIndex(List<ActivePunishment> active) {
        if (this.blacklistStore == null) {
            return;
        }
        for (ActivePunishment punishment : active) {
            if (punishment.type() != PunishmentType.BLACKLIST) {
                continue;
            }
            if (punishment.targetKey() != null && punishment.targetKey().startsWith("ip:")) {
                this.blacklistStore.putIpHash(punishment.targetKey(), punishment.expiresAt());
            } else if (punishment.targetId() != null) {
                this.blacklistStore.putPlayer(punishment.targetId(), punishment.expiresAt());
            }
        }
    }

    private void syncBlacklistCreate(PunishmentRecord record, String targetKey) {
        if (this.blacklistStore == null || record.type() != PunishmentType.BLACKLIST) {
            return;
        }
        if (record.targetType() == PunishmentTargetType.IP || (targetKey != null && targetKey.startsWith("ip:"))) {
            this.blacklistStore.putIpHash(targetKey, record.expiresAt());
            return;
        }
        if (record.targetId() != null) {
            this.blacklistStore.putPlayer(record.targetId(), record.expiresAt());
        }
    }

    private void syncBlacklistRevoke(
        PunishmentType type,
        PunishmentTargetType targetType,
        String targetKey
    ) {
        if (this.blacklistStore == null || type != PunishmentType.BLACKLIST) {
            return;
        }
        if (targetType == PunishmentTargetType.IP || (targetKey != null && targetKey.startsWith("ip:"))) {
            this.blacklistStore.removeIpHash(targetKey);
            return;
        }
        if (targetKey != null && targetKey.startsWith("player:")) {
            try {
                this.blacklistStore.removePlayer(UUID.fromString(targetKey.substring("player:".length())));
            } catch (RuntimeException ignored) {
            }
        }
    }

    private boolean alreadyCached(ActivePunishment active) {
        return this.cache.active(active.targetKey(), active.type())
            .map(existing -> existing.id().equals(active.id()))
            .orElse(false);
    }

    private PunishmentUpdatePayload payload(
        PunishmentRecord record,
        String targetKey,
        String action
    ) {
        return new PunishmentUpdatePayload(
            PayloadKind.PUNISHMENT_UPDATE,
            record.id().toString(),
            action,
            record.type().name(),
            record.targetType().name(),
            targetKey,
            record.targetId() == null ? null : record.targetId().toString(),
            record.targetName(),
            record.issuerId() == null ? null : record.issuerId().toString(),
            record.issuerName(),
            record.reason(),
            record.sourceServer(),
            record.createdAt().toString(),
            record.expiresAt() == null ? null : record.expiresAt().toString(),
            record.active(),
            System.currentTimeMillis()
        );
    }

    private PunishmentResult toResult(NetworkPublishResult result) {
        if (result == NetworkPublishResult.REJECTED || result == NetworkPublishResult.FAILED) {
            return PunishmentResult.TRANSPORT_UNAVAILABLE;
        }

        return PunishmentResult.CREATED;
    }

    private PunishmentResult toRevokeResult(NetworkPublishResult result) {
        if (result == NetworkPublishResult.REJECTED || result == NetworkPublishResult.FAILED) {
            return PunishmentResult.TRANSPORT_UNAVAILABLE;
        }

        return PunishmentResult.REVOKED;
    }

    private UUID uuid(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(UUID::fromString)
            .orElse(null);
    }

    private java.time.Instant instant(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(java.time.Instant::parse)
            .orElse(null);
    }

    private CompletableFuture<PunishmentResult> completed(PunishmentResult result) {
        return CompletableFuture.completedFuture(result);
    }
}
