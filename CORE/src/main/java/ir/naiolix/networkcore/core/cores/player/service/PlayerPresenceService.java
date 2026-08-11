package ir.naiolix.networkcore.core.cores.player.service;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.server.ServerRole;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PlayerPresencePayload;
import ir.naiolix.networkcore.common.payload.ServerHeartbeatPayload;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.cache.PlayerPresenceCache;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerActivityRepository;
import ir.naiolix.networkcore.core.cores.player.server.ServerRegistry;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.logger.Logger;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class PlayerPresenceService {

    private final NetworkService networkService;
    private final PlayerPresenceCache cache;
    private final PlayerActivityRepository repository;
    private final ServerRegistry serverRegistry;
    private final Supplier<PlayerSettings> settings;
    private final Logger logger;
    private final List<NetworkSubscription> subscriptions;

    public PlayerPresenceService(
        NetworkService networkService,
        PlayerPresenceCache cache,
        PlayerActivityRepository repository,
        ServerRegistry serverRegistry,
        Supplier<PlayerSettings> settings,
        Logger logger
    ) {
        this.networkService = networkService;
        this.cache = cache;
        this.repository = repository;
        this.serverRegistry = serverRegistry;
        this.settings = settings;
        this.logger = logger;
        this.subscriptions = new ArrayList<>();
    }

    public void start() {
        this.subscriptions.add(this.networkService.subscribe(
            NetworkChannel.PLAYER_STATE,
            this::handlePlayerState
        ));
        this.subscriptions.add(this.networkService.subscribe(
            NetworkChannel.HEARTBEAT,
            this::handleHeartbeat
        ));
    }

    public void stop() {
        for (NetworkSubscription subscription : this.subscriptions) {
            subscription.close();
        }

        this.subscriptions.clear();
        this.cache.clear();
    }

    public void publishLocalJoin(Player player) {
        publishPresence(player, PayloadKind.PLAYER_SERVER_SWITCH);
    }

    public void publishLocalQuit(Player player) {
        this.cache.offline(
            player.getUniqueId(),
            player.getName(),
            this.networkService.localServer().nodeId(),
            Instant.now()
        );
    }

    public void prune() {
        this.cache.prune(this.settings.get().network().playerCacheTtl());
    }

    public void hideFromPublicPresence(UUID uniqueId, String name, String serverId, Instant when) {
        this.repository.hideFromPublicPresence(uniqueId, name, serverId, when);
    }

    public void ensurePubliclyOffline(UUID uniqueId, String name, Instant when) {
        this.repository.ensurePubliclyOffline(uniqueId, name, when);
    }

    public void showPublicPresence(UUID uniqueId, String name, String serverId, Instant when) {
        this.repository.recordOnline(uniqueId, name, serverId, when);
    }

    private void publishPresence(Player player, PayloadKind kind) {
        PlayerPresencePayload payload = new PlayerPresencePayload(
            kind,
            player.getUniqueId().toString(),
            player.getName(),
            this.networkService.localServer().nodeId(),
            System.currentTimeMillis()
        );
        this.networkService.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void handlePlayerState(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.PLAYER_ONLINE
            || envelope.kind() == PayloadKind.PLAYER_OFFLINE
            || envelope.kind() == PayloadKind.PLAYER_SERVER_SWITCH) {
            PayloadCodec.decode(message.payload(), PlayerPresencePayload.class)
                .ifPresent(this::applyPresence);
        }
    }

    private void handleHeartbeat(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.SERVER_HEARTBEAT) {
            return;
        }

        PayloadCodec.decode(message.payload(), ServerHeartbeatPayload.class)
            .ifPresent(this::applyHeartbeat);
    }

    private void applyPresence(PlayerPresencePayload payload) {
        UUID uniqueId = UUID.fromString(payload.playerId());
        Instant when = Instant.ofEpochMilli(payload.timestamp());
        boolean vanished = isVanished(uniqueId);

        if (payload.kind() == PayloadKind.PLAYER_OFFLINE) {
            this.cache.offline(uniqueId, payload.playerName(), payload.serverId(), when);
            // Vanished players were already marked publicly offline at vanish time;
            // do not refresh lastKnownServer to their hidden location on quit.
            if (!vanished) {
                this.repository.recordOffline(
                    uniqueId,
                    payload.playerName(),
                    payload.serverId(),
                    when
                );
            }
            return;
        }

        this.cache.online(uniqueId, payload.playerName(), payload.serverId(), when);

        if (vanished) {
            this.repository.ensurePubliclyOffline(uniqueId, payload.playerName(), when);
            return;
        }

        if (payload.kind() == PayloadKind.PLAYER_ONLINE) {
            this.repository.recordOnline(uniqueId, payload.playerName(), payload.serverId(), when);
            return;
        }

        this.repository.recordServerSwitch(
            uniqueId,
            payload.playerName(),
            payload.serverId(),
            when
        );
    }

    private boolean isVanished(UUID uniqueId) {
        UtilityCore core = UtilityCore.current();
        return core != null
            && core.visibility() != null
            && core.visibility().isVanished(uniqueId);
    }

    private void applyHeartbeat(ServerHeartbeatPayload payload) {
        try {
            this.serverRegistry.heartbeat(
                payload.serverId(),
                payload.displayName(),
                ServerRole.valueOf(payload.role()),
                payload.publiclyVisible(),
                payload.onlinePlayers(),
                payload.tps(),
                Instant.ofEpochMilli(payload.timestamp()),
                payload.origin()
            );
        } catch (RuntimeException exception) {
            this.logger.warning("Ignored invalid server heartbeat from {}.", payload.serverId());
        }
    }
}
