package ir.naiolix.networkcore.core.cores.admin.service;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendPayload;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendResultPayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.util.compat.LegacyText;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NetworkSendService {

    private static final long REQUEST_TIMEOUT_TICKS = 100L;

    private final Plugin plugin;
    private final NetworkService network;
    private final MiniMessage miniMessage;
    private final Map<String, PendingSend> pending;
    private NetworkSubscription subscription;

    public NetworkSendService(Plugin plugin, NetworkService network) {
        this.plugin = plugin;
        this.network = network;
        this.miniMessage = MiniMessage.miniMessage();
        this.pending = new ConcurrentHashMap<>();
    }

    public void start() {
        this.subscription = this.network.subscribe(
            NetworkChannel.PLAYER_STATE,
            this::handleNetworkMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.pending.clear();
    }

    public void send(CommandSender sender, String inputName, String targetServerId) {
        String lookupName = VisibilityNames.lookupName(inputName);
        Optional<NetworkPlayerSnapshot> cached = PlayerCore.getInstance()
            .players()
            .findOnline(lookupName)
            .toCompletableFuture()
            .getNow(Optional.empty());
        Optional<Player> local = VisibilityNames.localPlayer(inputName);

        String playerId = cached
            .map(snapshot -> snapshot.uniqueId().toString())
            .orElseGet(() -> local.map(player -> player.getUniqueId().toString()).orElse(""));
        String playerName = cached
            .map(NetworkPlayerSnapshot::name)
            .orElseGet(() -> local.map(Player::getName).orElse(lookupName));
        String requestId = UUID.randomUUID().toString();

        this.pending.put(requestId, new PendingSend(sender));

        NetworkPlayerSendPayload payload = new NetworkPlayerSendPayload(
            PayloadKind.NETWORK_PLAYER_SEND,
            requestId,
            this.network.localServer().nodeId(),
            playerId,
            playerName,
            targetServerId,
            sender.getName(),
            System.currentTimeMillis()
        );

        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        ).whenComplete((result, throwable) -> {
            if (throwable != null
                || result == NetworkPublishResult.FAILED
                || result == NetworkPublishResult.REJECTED) {
                failPublish(requestId);
            }
        });

        Bukkit.getScheduler().runTaskLater(
            this.plugin,
            () -> timeout(requestId),
            REQUEST_TIMEOUT_TICKS
        );
    }

    private void handleNetworkMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.NETWORK_PLAYER_SEND_RESULT) {
            return;
        }

        PayloadCodec.decode(message.payload(), NetworkPlayerSendResultPayload.class)
            .ifPresent(this::handleResult);
    }

    private void handleResult(NetworkPlayerSendResultPayload result) {
        if (result.requestId() == null || result.requestId().isBlank()) {
            return;
        }

        PendingSend request = this.pending.remove(result.requestId());

        if (request == null) {
            return;
        }

        Bukkit.getScheduler().runTask(this.plugin, () -> sendResult(request, result));
    }

    private void sendResult(PendingSend request, NetworkPlayerSendResultPayload result) {
        if (!result.success()) {
            sendFailure(request.sender(), result.reason());
            return;
        }

        String name = visibleName(result.playerId(), result.playerName());
        String server = PlayerCore.getInstance().servers().displayName(result.targetServerId());
        send(request.sender(), "<gray>Sending <yellow>" + safe(name) + "</yellow> to "
            + "<yellow>" + safe(server) + "</yellow>.</gray>");
    }

    private void sendFailure(CommandSender sender, String reason) {
        if ("PLAYER_OFFLINE".equalsIgnoreCase(reason)) {
            send(sender, "<red>That player is not online on the network.</red>");
            return;
        }

        if ("SERVER_UNAVAILABLE".equalsIgnoreCase(reason)) {
            send(sender, "<red>That server is not available on the proxy.</red>");
            return;
        }

        if ("ACCESS_DENIED".equalsIgnoreCase(reason)) {
            send(sender, "<red>That player cannot access the target server.</red>");
            return;
        }

        send(sender, "<red>The network could not complete that send request.</red>");
    }

    private void failPublish(String requestId) {
        PendingSend request = this.pending.remove(requestId);

        if (request == null) {
            return;
        }

        Bukkit.getScheduler().runTask(
            this.plugin,
            () -> send(request.sender(), "<red>The network transport is not available.</red>")
        );
    }

    private void timeout(String requestId) {
        PendingSend request = this.pending.remove(requestId);

        if (request == null) {
            return;
        }

        send(request.sender(), "<red>The proxy did not answer the send request in time.</red>");
    }

    private String visibleName(String playerId, String fallback) {
        if (playerId == null || playerId.isBlank()) {
            return fallback;
        }

        try {
            return VisibilityNames.visibleName(UUID.fromString(playerId), fallback);
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }

    private void send(CommandSender sender, String message) {
        if (sender == null) {
            return;
        }

        if (sender instanceof Player player && !player.isOnline()) {
            return;
        }

        LegacyText.send(sender, this.miniMessage.deserialize(message));
    }

    private String safe(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }

    private record PendingSend(CommandSender sender) {
    }
}
