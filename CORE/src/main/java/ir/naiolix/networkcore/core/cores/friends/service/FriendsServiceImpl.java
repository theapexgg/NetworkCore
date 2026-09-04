package ir.naiolix.networkcore.core.cores.friends.service;

import ir.naiolix.networkcore.api.friends.FriendCounts;
import ir.naiolix.networkcore.api.friends.FriendEntry;
import ir.naiolix.networkcore.api.friends.FriendOperationResult;
import ir.naiolix.networkcore.api.friends.FriendsService;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.FriendsQueryPayload;
import ir.naiolix.networkcore.common.payload.FriendsQueryResultPayload;
import ir.naiolix.networkcore.common.payload.FriendsUpdatePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.friends.model.FriendRecord;
import ir.naiolix.networkcore.core.cores.friends.repository.FriendRepository;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.BiConsumer;

public final class FriendsServiceImpl implements FriendsService {

    private final FriendRepository repository;
    private final PlayerNetworkApiService players;
    private final NetworkService network;
    private NetworkSubscription subscription;
    private BiConsumer<UUID, UUID> updateListener;

    public FriendsServiceImpl(
        FriendRepository repository,
        PlayerNetworkApiService players,
        NetworkService network
    ) {
        this.repository = repository;
        this.players = players;
        this.network = network;
    }

    public void onUpdate(BiConsumer<UUID, UUID> listener) {
        this.updateListener = listener;
    }

    public void start() {
        this.subscription = this.network.subscribe(NetworkChannel.FRIENDS, this::handleMessage);
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;
        if (current != null) {
            current.close();
        }
    }

    public FriendRepository repository() {
        return this.repository;
    }

    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return this.players.onlinePlayers();
    }

    @Override
    public CompletionStage<FriendCounts> counts(UUID playerId) {
        CompletableFuture<Long> total = this.repository.countFriends(playerId);
        CompletableFuture<Long> pending = this.repository.countPending(playerId);
        CompletableFuture<List<UUID>> members = this.repository.friendMemberIds(playerId);

        return CompletableFuture.allOf(total, pending, members).thenApply(ignored -> {
            Set<UUID> online = new HashSet<>();
            for (NetworkPlayerSnapshot snapshot : this.players.onlinePlayers()) {
                if (!VisibilityNames.isVanished(snapshot.uniqueId())) {
                    online.add(snapshot.uniqueId());
                }
            }

            int onlineCount = 0;
            for (UUID friendId : members.join()) {
                if (online.contains(friendId)) {
                    onlineCount++;
                }
            }

            return new FriendCounts(
                total.join().intValue(),
                onlineCount,
                pending.join().intValue()
            );
        });
    }

    @Override
    public CompletionStage<List<FriendEntry>> friends(UUID playerId) {
        return this.repository.friends(playerId).thenApply(records -> toEntries(playerId, records, false));
    }

    @Override
    public CompletionStage<List<FriendEntry>> onlineFriends(UUID playerId) {
        return this.repository.friends(playerId).thenApply(records -> toEntries(playerId, records, true));
    }

    @Override
    public CompletionStage<List<FriendEntry>> pending(UUID playerId) {
        return this.repository.pending(playerId).thenApply(records -> toEntries(playerId, records, false));
    }

    @Override
    public CompletionStage<FriendOperationResult> request(
        UUID requesterId,
        String requesterName,
        UUID recipientId,
        String recipientName
    ) {
        return this.repository.request(requesterId, requesterName, recipientId, recipientName)
            .thenApply(result -> {
                FriendOperationResult mapped = map(result);
                if (mapped == FriendOperationResult.SENT || mapped == FriendOperationResult.ACCEPTED) {
                    publishUpdate("request", requesterId, requesterName, recipientId, recipientName, mapped);
                }
                return mapped;
            });
    }

    @Override
    public CompletionStage<FriendOperationResult> accept(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return this.repository.accept(viewerId, targetId).thenApply(result -> {
            FriendOperationResult mapped = map(result);
            if (mapped == FriendOperationResult.ACCEPTED) {
                publishUpdate("accept", viewerId, viewerName, targetId, targetName, mapped);
            }
            return mapped;
        });
    }

    @Override
    public CompletionStage<FriendOperationResult> deny(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return this.repository.deny(viewerId, targetId).thenApply(result -> {
            FriendOperationResult mapped = map(result);
            if (mapped == FriendOperationResult.DENIED) {
                publishUpdate("deny", viewerId, viewerName, targetId, targetName, mapped);
            }
            return mapped;
        });
    }

    @Override
    public CompletionStage<FriendOperationResult> remove(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return this.repository.remove(viewerId, targetId).thenApply(result -> {
            FriendOperationResult mapped = map(result);
            if (mapped == FriendOperationResult.REMOVED) {
                publishUpdate("remove", viewerId, viewerName, targetId, targetName, mapped);
            }
            return mapped;
        });
    }

    @Override
    public CompletionStage<Optional<FriendIdentity>> resolve(String name) {
        String lookup = VisibilityNames.lookupName(name);
        return this.players.findOnline(lookup).thenCompose(online -> {
            if (online.isPresent()) {
                NetworkPlayerSnapshot snapshot = online.get();
                return CompletableFuture.completedFuture(Optional.of(
                    new FriendIdentity(snapshot.uniqueId(), snapshot.name())
                ));
            }
            return this.players.findActivity(lookup)
                .thenApply(activity -> activity.map(this::identity));
        });
    }

    private FriendIdentity identity(NetworkPlayerActivity activity) {
        return new FriendIdentity(activity.uniqueId(), activity.name());
    }

    private List<FriendEntry> toEntries(UUID viewerId, List<FriendRecord> records, boolean onlineOnly) {
        Map<UUID, NetworkPlayerSnapshot> online = new HashMap<>();
        for (NetworkPlayerSnapshot snapshot : this.players.onlinePlayers()) {
            if (!VisibilityNames.isVanished(snapshot.uniqueId())) {
                online.put(snapshot.uniqueId(), snapshot);
            }
        }

        List<FriendEntry> entries = new ArrayList<>(records.size());
        for (FriendRecord record : records) {
            UUID otherId = record.otherId(viewerId);
            NetworkPlayerSnapshot snapshot = online.get(otherId);
            boolean isOnline = snapshot != null;
            if (onlineOnly && !isOnline) {
                continue;
            }
            entries.add(new FriendEntry(
                otherId,
                record.otherName(viewerId),
                record.status(),
                isOnline,
                isOnline ? snapshot.serverId() : ""
            ));
        }
        return entries;
    }

    private void publishUpdate(
        String action,
        UUID playerId,
        String playerName,
        UUID targetId,
        String targetName,
        FriendOperationResult result
    ) {
        FriendsUpdatePayload payload = new FriendsUpdatePayload(
            PayloadKind.FRIENDS_UPDATE,
            action,
            playerId.toString(),
            playerName,
            targetId.toString(),
            targetName,
            result.name(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.FRIENDS,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
        notifyLocalUpdate(playerId, targetId);
    }

    private void notifyLocalUpdate(UUID playerId, UUID targetId) {
        BiConsumer<UUID, UUID> listener = this.updateListener;
        if (listener != null) {
            listener.accept(playerId, targetId);
        }
    }

    private void handleMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);
        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.FRIENDS_UPDATE) {
            PayloadCodec.decode(message.payload(), FriendsUpdatePayload.class)
                .ifPresent(update -> {
                    UUID playerId = parseUuid(update.playerId());
                    UUID targetId = parseUuid(update.targetId());
                    if (playerId != null && targetId != null) {
                        notifyLocalUpdate(playerId, targetId);
                    }
                });
            return;
        }

        if (envelope.kind() == PayloadKind.FRIENDS_QUERY) {
            PayloadCodec.decode(message.payload(), FriendsQueryPayload.class)
                .ifPresent(query -> handleQuery(query, message.sourceNode()));
        }
    }

    private UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void handleQuery(FriendsQueryPayload query, String sourceNode) {
        UUID playerId;
        try {
            playerId = UUID.fromString(query.playerId());
        } catch (RuntimeException exception) {
            replyError(query, sourceNode, "invalid playerId");
            return;
        }

        String op = query.op() == null ? "" : query.op().toLowerCase(Locale.ROOT);
        CompletionStage<?> stage = switch (op) {
            case "counts" -> counts(playerId).thenAccept(counts -> replyCounts(query, sourceNode, counts));
            case "list" -> friends(playerId).thenAccept(entries -> replyEntries(query, sourceNode, entries, 0));
            case "online" -> onlineFriends(playerId).thenAccept(entries -> replyEntries(query, sourceNode, entries, 0));
            case "pending" -> pending(playerId).thenAccept(entries -> replyEntries(query, sourceNode, entries, entries.size()));
            case "request" -> mutate(query, sourceNode, playerId, this::request);
            case "accept" -> mutate(query, sourceNode, playerId, this::accept);
            case "deny" -> mutate(query, sourceNode, playerId, this::deny);
            case "remove" -> mutate(query, sourceNode, playerId, this::remove);
            default -> {
                replyError(query, sourceNode, "unknown op");
                yield CompletableFuture.completedFuture(null);
            }
        };

        stage.exceptionally(throwable -> {
            replyError(query, sourceNode, throwable.getMessage() == null ? "failed" : throwable.getMessage());
            return null;
        });
    }

    @FunctionalInterface
    private interface Mutator {
        CompletionStage<FriendOperationResult> apply(
            UUID viewerId,
            String viewerName,
            UUID targetId,
            String targetName
        );
    }

    private CompletionStage<Void> mutate(
        FriendsQueryPayload query,
        String sourceNode,
        UUID playerId,
        Mutator mutator
    ) {
        UUID targetId;
        try {
            targetId = UUID.fromString(query.targetId());
        } catch (RuntimeException exception) {
            replyError(query, sourceNode, "invalid targetId");
            return CompletableFuture.completedFuture(null);
        }

        String playerName = query.playerName() == null ? "" : query.playerName();
        String targetName = query.targetName() == null ? "" : query.targetName();
        return mutator.apply(playerId, playerName, targetId, targetName)
            .thenAccept(result -> replyMutation(query, sourceNode, result));
    }

    private void replyCounts(FriendsQueryPayload query, String sourceNode, FriendCounts counts) {
        publishResult(new FriendsQueryResultPayload(
            PayloadKind.FRIENDS_QUERY_RESULT,
            query.requestId(),
            query.op(),
            query.playerId(),
            true,
            null,
            counts.total(),
            counts.online(),
            counts.pending(),
            List.of(),
            System.currentTimeMillis()
        ), sourceNode);
    }

    private void replyEntries(
        FriendsQueryPayload query,
        String sourceNode,
        List<FriendEntry> entries,
        int pendingHint
    ) {
        List<FriendsQueryResultPayload.FriendEntryDto> dtos = new ArrayList<>(entries.size());
        int online = 0;
        for (FriendEntry entry : entries) {
            if (entry.online()) {
                online++;
            }
            dtos.add(new FriendsQueryResultPayload.FriendEntryDto(
                entry.uniqueId().toString(),
                entry.name(),
                entry.status(),
                entry.online(),
                entry.serverId()
            ));
        }

        int pending = "pending".equalsIgnoreCase(query.op()) ? entries.size() : pendingHint;
        publishResult(new FriendsQueryResultPayload(
            PayloadKind.FRIENDS_QUERY_RESULT,
            query.requestId(),
            query.op(),
            query.playerId(),
            true,
            null,
            "pending".equalsIgnoreCase(query.op()) ? 0 : entries.size(),
            online,
            pending,
            dtos,
            System.currentTimeMillis()
        ), sourceNode);
    }

    private void replyMutation(
        FriendsQueryPayload query,
        String sourceNode,
        FriendOperationResult result
    ) {
        publishResult(new FriendsQueryResultPayload(
            PayloadKind.FRIENDS_QUERY_RESULT,
            query.requestId(),
            query.op(),
            query.playerId(),
            result != FriendOperationResult.FAILED,
            result.name(),
            0,
            0,
            0,
            List.of(),
            System.currentTimeMillis()
        ), sourceNode);
    }

    private void replyError(FriendsQueryPayload query, String sourceNode, String error) {
        publishResult(new FriendsQueryResultPayload(
            PayloadKind.FRIENDS_QUERY_RESULT,
            query.requestId(),
            query.op(),
            query.playerId(),
            false,
            error,
            0,
            0,
            0,
            List.of(),
            System.currentTimeMillis()
        ), sourceNode);
    }

    private void publishResult(FriendsQueryResultPayload payload, String sourceNode) {
        String target = sourceNode == null || sourceNode.isBlank() ? "*" : sourceNode;
        this.network.publish(
            NetworkChannel.FRIENDS,
            NetworkMessageType.RESPONSE,
            target,
            PayloadCodec.encode(payload)
        );
    }

    private static FriendOperationResult map(
        ir.naiolix.networkcore.core.cores.friends.model.FriendOperationResult result
    ) {
        return FriendOperationResult.valueOf(result.name());
    }
}
