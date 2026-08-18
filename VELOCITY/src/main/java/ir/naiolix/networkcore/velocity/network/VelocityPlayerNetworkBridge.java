package ir.naiolix.networkcore.velocity.network;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PlayerPresenceHeartbeatPayload;
import ir.naiolix.networkcore.common.payload.PlayerPresencePayload;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendPayload;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendResultPayload;
import ir.naiolix.networkcore.common.payload.NetworkServerSendAllPayload;
import ir.naiolix.networkcore.common.payload.PlayerTransferRequestPayload;
import ir.naiolix.networkcore.common.payload.ServerHeartbeatPayload;
import ir.naiolix.networkcore.common.payload.StaffTransferPayload;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocitySettings;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class VelocityPlayerNetworkBridge {

    private final ProxyServer proxy;
    private final Object plugin;
    private final DefaultNetworkService networkService;
    private final Supplier<VelocitySettings> settings;
    private final VelocityLogger logger;
    private ScheduledTask heartbeatTask;
    private NetworkSubscription transferSubscription;
    private final Map<UUID, Long> staffRequestedTransfers;

    public VelocityPlayerNetworkBridge(
        ProxyServer proxy,
        Object plugin,
        DefaultNetworkService networkService,
        Supplier<VelocitySettings> settings,
        VelocityLogger logger
    ) {
        this.proxy = proxy;
        this.plugin = plugin;
        this.networkService = networkService;
        this.settings = settings;
        this.logger = logger;
        this.staffRequestedTransfers = new ConcurrentHashMap<>();
    }

    public void start() {
        this.transferSubscription = this.networkService.subscribe(
            NetworkChannel.PLAYER_STATE,
            this::handlePlayerState
        );
        startHeartbeats();
    }

    public void stop() {
        ScheduledTask current = this.heartbeatTask;
        this.heartbeatTask = null;

        if (current != null) {
            current.cancel();
        }

        if (this.transferSubscription != null) {
            this.transferSubscription.close();
            this.transferSubscription = null;
        }

        this.staffRequestedTransfers.clear();
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        publishPresence(
            event.getPlayer(),
            currentServer(event.getPlayer()),
            PayloadKind.PLAYER_ONLINE
        );
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        String serverId = event.getServer().getServerInfo().getName();
        String previous = event.getPreviousServer()
            .map(server -> server.getServerInfo().getName())
            .orElse("unknown");
        Player player = event.getPlayer();

        boolean requestedByStaffCommand = staffTransferRequested(player);
        publishPresence(player, serverId, PayloadKind.PLAYER_SERVER_SWITCH);

        publishStaffTransfer(player, previous, serverId, requestedByStaffCommand);
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        publishPresence(
            event.getPlayer(),
            currentServer(event.getPlayer()),
            PayloadKind.PLAYER_OFFLINE
        );
    }

    private void handlePlayerState(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.PLAYER_TRANSFER_REQUEST) {
            PayloadCodec.decode(message.payload(), PlayerTransferRequestPayload.class)
                .ifPresent(this::handleTransferRequest);
            return;
        }

        if (envelope.kind() == PayloadKind.NETWORK_PLAYER_SEND) {
            PayloadCodec.decode(message.payload(), NetworkPlayerSendPayload.class)
                .ifPresent(this::handlePlayerSend);
            return;
        }

        if (envelope.kind() == PayloadKind.NETWORK_SERVER_SEND_ALL) {
            PayloadCodec.decode(message.payload(), NetworkServerSendAllPayload.class)
                .ifPresent(this::handleServerSendAll);
        }
    }

    private void handleTransferRequest(PlayerTransferRequestPayload payload) {
        UUID uniqueId = UUID.fromString(payload.playerId());
        Optional<Player> player = this.proxy.getPlayer(uniqueId);
        Optional<RegisteredServer> server = this.proxy.getServer(payload.targetServerId());

        if (player.isEmpty() || server.isEmpty()) {
            return;
        }

        if (hidden(payload.targetServerId()) && !canAccess(player.get())) {
            this.logger.warning(
                "Rejected hidden-server transfer for {} to {}.",
                payload.playerName(),
                payload.targetServerId()
            );
            return;
        }

        if (payload.staffRequest()) {
            this.staffRequestedTransfers.put(uniqueId, System.currentTimeMillis());
        }

        player.get().createConnectionRequest(server.get()).fireAndForget();
    }


    private void handlePlayerSend(NetworkPlayerSendPayload payload) {
        Optional<Player> player = resolvePlayer(payload);
        Optional<RegisteredServer> server = this.proxy.getServer(payload.targetServerId());

        if (player.isEmpty()) {
            publishPlayerSendResult(payload, false, "PLAYER_OFFLINE", null);
            return;
        }

        if (server.isEmpty()) {
            publishPlayerSendResult(payload, false, "SERVER_UNAVAILABLE", player.get());
            return;
        }

        if (hidden(payload.targetServerId()) && !canAccess(player.get())) {
            this.logger.warning(
                "Rejected hidden-server admin transfer for {} to {}.",
                player.get().getUsername(),
                payload.targetServerId()
            );
            publishPlayerSendResult(payload, false, "ACCESS_DENIED", player.get());
            return;
        }

        player.get().createConnectionRequest(server.get()).fireAndForget();
        publishPlayerSendResult(payload, true, "OK", player.get());
    }

    private Optional<Player> resolvePlayer(NetworkPlayerSendPayload payload) {
        String playerId = payload.playerId();

        if (playerId != null && !playerId.isBlank()) {
            try {
                Optional<Player> byId = this.proxy.getPlayer(UUID.fromString(playerId));

                if (byId.isPresent()) {
                    return byId;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        String playerName = payload.playerName();

        if (playerName == null || playerName.isBlank()) {
            return Optional.empty();
        }

        return this.proxy.getAllPlayers()
            .stream()
            .filter(player -> player.getUsername().equalsIgnoreCase(playerName))
            .findFirst();
    }

    private void publishPlayerSendResult(
        NetworkPlayerSendPayload request,
        boolean success,
        String reason,
        Player player
    ) {
        String requestId = request.requestId();
        String sourceNode = request.sourceNode();

        if (requestId == null || requestId.isBlank()
            || sourceNode == null || sourceNode.isBlank()) {
            return;
        }

        NetworkPlayerSendResultPayload result = new NetworkPlayerSendResultPayload(
            PayloadKind.NETWORK_PLAYER_SEND_RESULT,
            requestId,
            success,
            reason,
            player == null ? request.playerId() : player.getUniqueId().toString(),
            player == null ? request.playerName() : player.getUsername(),
            request.targetServerId(),
            System.currentTimeMillis()
        );
        this.networkService.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            sourceNode,
            PayloadCodec.encode(result)
        );
    }

    private void handleServerSendAll(NetworkServerSendAllPayload payload) {
        Optional<RegisteredServer> target = this.proxy.getServer(payload.targetServerId());

        if (target.isEmpty()) {
            return;
        }

        for (Player player : this.proxy.getAllPlayers()) {
            String current = currentServer(player);

            if (!sameServer(current, payload.sourceServerId())) {
                continue;
            }

            if (hidden(payload.targetServerId()) && !canAccess(player)) {
                continue;
            }

            player.createConnectionRequest(target.get()).fireAndForget();
        }
    }

    private void publishPresence(Player player, String serverId, PayloadKind kind) {
        PlayerPresencePayload payload = new PlayerPresencePayload(
            kind,
            player.getUniqueId().toString(),
            player.getUsername(),
            serverId,
            System.currentTimeMillis()
        );
        this.networkService.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void publishStaffTransfer(
        Player player,
        String fromServer,
        String toServer,
        boolean staffRequested
    ) {
        if (unknownServer(fromServer) || sameServer(fromServer, toServer)) {
            return;
        }

        StaffTransferPayload payload = new StaffTransferPayload(
            PayloadKind.STAFF_TRANSFER,
            player.getUniqueId().toString(),
            player.getUsername(),
            fromServer,
            toServer,
            System.currentTimeMillis()
        );

        sendProxyStaffTransfer(payload);
        this.networkService.publish(
            NetworkChannel.STAFF_ALERT,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );

        if (!staffRequested && !canSendTransferAlert(player)) {
            this.logger.info(
                "Published staff transfer alert for {} without request marker.",
                player.getUsername()
            );
        }
    }

    private void sendProxyStaffTransfer(StaffTransferPayload payload) {
        Component component = transferComponent(payload);

        for (Player receiver : this.proxy.getAllPlayers()) {
            if (canReceiveTransferAlert(receiver)) {
                receiver.sendMessage(component);
            }
        }
    }

    private Component transferComponent(StaffTransferPayload payload) {
        String message = "<gray>[</gray><gold><bold>STAFF</bold></gold>"
            + "<gray>]</gray> <white>" + safe(payload.playerName()) + "</white>"
            + " <gray>moved</gray> <yellow>" + safe(displayName(payload.fromServerId()))
            + "</yellow> <gray>→</gray> <yellow>" + safe(displayName(payload.toServerId()))
            + "</yellow><gray>.</gray>";
        return MiniMessage.miniMessage().deserialize(message);
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private boolean canReceiveTransferAlert(Player player) {
        return this.settings.get().player().staffTransferReceivePermissions()
            .stream()
            .anyMatch(player::hasPermission);
    }

    private void startHeartbeats() {
        Duration interval = this.settings.get().player().heartbeatInterval();
        this.heartbeatTask = this.proxy.getScheduler()
            .buildTask(this.plugin, this::publishHeartbeats)
            .repeat(interval.toMillis(), TimeUnit.MILLISECONDS)
            .schedule();
    }

    private void publishHeartbeats() {
        for (RegisteredServer registeredServer : this.proxy.getAllServers()) {
            publishBackendHeartbeat(registeredServer);
        }

        publishPresenceHeartbeat();
    }

    private void publishPresenceHeartbeat() {
        List<PlayerPresenceHeartbeatPayload.Entry> players = new ArrayList<>();

        for (Player player : this.proxy.getAllPlayers()) {
            String serverId = currentServer(player);

            if (unknownServer(serverId)) {
                continue;
            }

            players.add(new PlayerPresenceHeartbeatPayload.Entry(
                player.getUniqueId().toString(),
                player.getUsername(),
                serverId
            ));
        }

        if (players.isEmpty()) {
            return;
        }

        PlayerPresenceHeartbeatPayload payload = new PlayerPresenceHeartbeatPayload(
            PayloadKind.PLAYER_PRESENCE_HEARTBEAT,
            System.currentTimeMillis(),
            players
        );
        this.networkService.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.HEARTBEAT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void publishBackendHeartbeat(RegisteredServer registeredServer) {
        String serverId = registeredServer.getServerInfo().getName();
        ServerHeartbeatPayload payload = new ServerHeartbeatPayload(
            PayloadKind.SERVER_HEARTBEAT,
            serverId,
            displayName(serverId),
            "BACKEND",
            !hidden(serverId),
            registeredServer.getPlayersConnected().size(),
            0.0D,
            System.currentTimeMillis(),
            "VELOCITY"
        );
        this.networkService.publish(
            NetworkChannel.HEARTBEAT,
            NetworkMessageType.HEARTBEAT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private String currentServer(Player player) {
        return player.getCurrentServer()
            .map(connection -> connection.getServer().getServerInfo().getName())
            .orElse("unknown");
    }

    private String displayName(String serverId) {
        String configured = this.settings.get().player().serverDisplayNames().get(serverId);

        if (configured != null && !configured.isBlank()) {
            return configured;
        }

        String normalized = serverId.toLowerCase(Locale.ROOT);
        return this.settings.get().player().serverDisplayNames().entrySet()
            .stream()
            .filter(entry -> entry.getKey().toLowerCase(Locale.ROOT).equals(normalized))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(serverId);
    }

    private boolean hidden(String serverId) {
        Set<String> hidden = this.settings.get().player().hiddenServers();
        String normalized = serverId.toLowerCase(Locale.ROOT);

        return hidden.stream()
            .map(value -> value.toLowerCase(Locale.ROOT))
            .anyMatch(normalized::equals);
    }

    private boolean canAccess(Player player) {
        String permission = this.settings.get().player().hiddenBypassPermission();
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    private boolean canSendTransferAlert(Player player) {
        String permission = this.settings.get().player().staffTransferAlertPermission();
        return permission != null && !permission.isBlank() && player.hasPermission(permission);
    }

    private boolean staffTransferRequested(Player player) {
        Long timestamp = this.staffRequestedTransfers.remove(player.getUniqueId());

        if (timestamp == null) {
            return false;
        }

        return System.currentTimeMillis() - timestamp < 30000L;
    }

    private boolean sameServer(String first, String second) {
        return first.equalsIgnoreCase(second);
    }

    private boolean unknownServer(String serverId) {
        return serverId == null
            || serverId.isBlank()
            || serverId.equalsIgnoreCase("unknown");
    }
}
