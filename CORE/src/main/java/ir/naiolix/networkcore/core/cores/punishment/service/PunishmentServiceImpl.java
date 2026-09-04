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

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
        this.repository.activePunishments().thenAccept(actives -> {
            this.cache.replaceAll(actives);
            rebuildPunishmentIndex(actives);
        });
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }
    }

    @Override
    public CompletionStage<PunishmentResult> create(PunishmentCreateRequest request) {
        if (!requiresActiveUniqueness(request.type())) {
            return createNew(request);
        }

        return this.repository.active(request.targetKey(), request.type())
            .thenCompose(existing -> {
                if (existing.isEmpty()) {
                    return createNew(request);
                }

                return this.repository.revoke(
                    request.targetKey(),
                    request.type(),
                    request.issuerId(),
                    request.issuerName(),
                    "Overwritten by new " + request.type().name()
                ).thenCompose(ignored -> {
                    this.cache.remove(request.targetKey(), request.type());
                    removePunishmentIndex(request.type(), request.targetKey(), request.targetId());
                    return createNew(request);
                });
            });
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
                this.cache.remove(targetKey, type);
                removePunishmentIndex(type, targetKey, null);
                if (!changed) {
                    return publishRevoked(type, targetType, targetKey, issuerId, issuerName, reason)
                        .thenApply(ignored -> PunishmentResult.NOT_ACTIVE);
                }

                return publishRevoked(type, targetType, targetKey, issuerId, issuerName, reason);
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
    public CompletionStage<List<PunishmentRecord>> staffHistory(UUID issuerId, int limit) {
        return this.repository.staffHistory(issuerId, Set.of(), limit, 0);
    }

    @Override
    public CompletionStage<List<PunishmentRecord>> listActive(PunishmentType type, int limit) {
        return this.repository.listActive(type, limit);
    }

    public List<ActivePunishment> cachedActives(PunishmentType filter) {
        return this.cache.list(filter);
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
        String targetKey = "player:" + targetId;
        Instant now = Instant.now();
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            return revoke(
                type,
                PunishmentTargetType.PLAYER,
                targetKey,
                issuerId,
                issuerName,
                reason == null ? "Expired" : reason
            );
        }

        return this.repository.updateExpiry(targetKey, type, expiresAt)
            .thenCompose(updated -> {
                if (updated.isEmpty()) {
                    return completed(PunishmentResult.NOT_ACTIVE);
                }

                PunishmentRecord record = updated.get();
                this.cache.put(ActivePunishment.from(record, targetKey));
                return publishUpdated(record, targetKey);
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
        return this.repository.active("player:" + targetId, type)
            .thenCompose(existing -> {
                if (existing.isEmpty()) {
                    return completed(PunishmentResult.NOT_ACTIVE);
                }

                PunishmentRecord record = existing.get();
                if (record.expiresAt() == null) {
                    return completed(PunishmentResult.CREATED);
                }

                Instant reduced = record.expiresAt().minusMillis(Math.max(0L, reduceMs));
                return updateExpiry(targetId, type, reduced, issuerId, issuerName, reason);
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
        return this.repository.activePunishments().thenAccept(actives -> {
            this.cache.replaceAll(actives);
            rebuildPunishmentIndex(actives);
        });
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
                writePunishmentIndex(record, request.targetKey());
            }

            this.enforcement.enforceCreated(active);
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

    private CompletionStage<PunishmentResult> publishUpdated(
        PunishmentRecord record,
        String targetKey
    ) {
        PunishmentUpdatePayload payload = payload(record, targetKey, "updated");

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
            playerIdFromTargetKey(targetKey),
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
            removePunishmentIndex(type, payload.targetKey(), uuid(payload.targetId()));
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
        if (!payload.active()) {
            return;
        }

        boolean known = alreadyCached(active);
        this.cache.put(active);
        writePunishmentIndex(type, payload.targetKey(), uuid(payload.targetId()), instant(payload.expiresAt()));
        if (!"updated".equalsIgnoreCase(payload.action()) && !known) {
            this.enforcement.enforceCreated(active);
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

    private void rebuildPunishmentIndex(List<ActivePunishment> actives) {
        if (this.blacklistStore == null) {
            return;
        }

        Map<UUID, Instant> blacklistPlayers = new HashMap<>();
        Map<String, Instant> ips = new HashMap<>();
        Map<UUID, Instant> banPlayers = new HashMap<>();
        for (ActivePunishment active : actives) {
            if (active.type() == PunishmentType.BAN && active.targetId() != null) {
                banPlayers.put(active.targetId(), active.expiresAt());
                continue;
            }
            if (active.type() != PunishmentType.BLACKLIST) {
                continue;
            }
            if (active.targetId() != null) {
                blacklistPlayers.put(active.targetId(), active.expiresAt());
            } else if (active.targetKey() != null && active.targetKey().regionMatches(true, 0, "ip:", 0, 3)) {
                ips.put(active.targetKey().substring(3), active.expiresAt());
            }
        }

        try {
            this.blacklistStore.replacePlayers(blacklistPlayers);
            this.blacklistStore.replaceIps(ips);
            this.blacklistStore.replaceBanPlayers(banPlayers);
        } catch (RuntimeException ignored) {
        }
    }

    private void writePunishmentIndex(PunishmentRecord record, String targetKey) {
        writePunishmentIndex(record.type(), targetKey, record.targetId(), record.expiresAt());
    }

    private void writePunishmentIndex(
        PunishmentType type,
        String targetKey,
        UUID targetId,
        Instant expiresAt
    ) {
        if (this.blacklistStore == null) {
            return;
        }

        try {
            if (type == PunishmentType.BAN) {
                UUID playerId = targetId != null ? targetId : uuid(playerIdFromTargetKey(targetKey));
                if (playerId != null) {
                    this.blacklistStore.putBanPlayer(playerId, expiresAt);
                }
                return;
            }

            if (type != PunishmentType.BLACKLIST) {
                return;
            }

            UUID playerId = targetId != null ? targetId : uuid(playerIdFromTargetKey(targetKey));
            if (playerId != null) {
                this.blacklistStore.putPlayer(playerId, expiresAt);
                return;
            }
            if (targetKey != null && targetKey.regionMatches(true, 0, "ip:", 0, 3)) {
                this.blacklistStore.putIpHash(targetKey.substring(3), expiresAt);
            }
        } catch (RuntimeException ignored) {
        }
    }

    private void removePunishmentIndex(PunishmentType type, String targetKey, UUID targetId) {
        if (this.blacklistStore == null) {
            return;
        }

        try {
            if (type == PunishmentType.BAN) {
                UUID playerId = targetId != null ? targetId : uuid(playerIdFromTargetKey(targetKey));
                if (playerId != null) {
                    this.blacklistStore.removeBanPlayer(playerId);
                }
                return;
            }

            if (type != PunishmentType.BLACKLIST) {
                return;
            }

            UUID playerId = targetId != null ? targetId : uuid(playerIdFromTargetKey(targetKey));
            if (playerId != null) {
                this.blacklistStore.removePlayer(playerId);
                return;
            }
            if (targetKey != null && targetKey.regionMatches(true, 0, "ip:", 0, 3)) {
                this.blacklistStore.removeIpHash(targetKey.substring(3));
            }
        } catch (RuntimeException ignored) {
        }
    }

    private String playerIdFromTargetKey(String targetKey) {
        if (targetKey == null || !targetKey.regionMatches(true, 0, "player:", 0, 7)) {
            return null;
        }

        String id = targetKey.substring(7);
        return uuid(id) == null ? null : id;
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
