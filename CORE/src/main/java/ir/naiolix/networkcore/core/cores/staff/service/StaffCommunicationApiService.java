package ir.naiolix.networkcore.core.cores.staff.service;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.server.NetworkServerService;
import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.api.staff.StaffCommunicationService;
import ir.naiolix.networkcore.api.staff.StaffMessageResult;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.StaffMessagePayload;
import ir.naiolix.networkcore.common.payload.StaffTransferPayload;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.staff.message.StaffMessageRenderer;
import ir.naiolix.networkcore.core.cores.staff.policy.StaffChannelPolicy;
import ir.naiolix.networkcore.core.cores.staff.repository.StaffHistoryRepository;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

public final class StaffCommunicationApiService implements StaffCommunicationService {

    private final NetworkCorePlugin plugin;
    private final NetworkService networkService;
    private final NetworkServerService serverService;
    private final StaffHistoryRepository historyRepository;
    private final LuckPermsHook luckPerms;
    private final FrequencyService frequencyService;
    private final Supplier<StaffSettings> settings;
    private final StaffMessageRenderer renderer;
    private final StaffChannelPolicy policy;
    private final List<NetworkSubscription> subscriptions;

    public StaffCommunicationApiService(
        NetworkCorePlugin plugin,
        NetworkService networkService,
        NetworkServerService serverService,
        StaffHistoryRepository historyRepository,
        LuckPermsHook luckPerms,
        FrequencyService frequencyService,
        Supplier<StaffSettings> settings,
        StaffMessageRenderer renderer,
        StaffChannelPolicy policy
    ) {
        this.plugin = plugin;
        this.networkService = networkService;
        this.serverService = serverService;
        this.historyRepository = historyRepository;
        this.luckPerms = luckPerms;
        this.frequencyService = frequencyService;
        this.settings = settings;
        this.renderer = renderer;
        this.policy = policy;
        this.subscriptions = new ArrayList<>();
    }

    public void start() {
        this.subscriptions.add(this.networkService.subscribe(
            NetworkChannel.STAFF_CHAT,
            this::handleNetworkMessage
        ));
        this.subscriptions.add(this.networkService.subscribe(
            NetworkChannel.ADMIN_CHAT,
            this::handleNetworkMessage
        ));
        this.subscriptions.add(this.networkService.subscribe(
            NetworkChannel.STAFF_ALERT,
            this::handleNetworkMessage
        ));
    }

    public void stop() {
        for (NetworkSubscription subscription : this.subscriptions) {
            subscription.close();
        }

        this.subscriptions.clear();
    }

    @Override
    public CompletionStage<StaffMessageResult> publish(
        StaffChannel channel,
        UUID senderId,
        String senderName,
        String message
    ) {
        String cleanMessage = cleanMessage(message);

        if (cleanMessage.isBlank()) {
            return completed(StaffMessageResult.EMPTY_MESSAGE);
        }

        if (!rateLimit(channel, senderId)) {
            return completed(StaffMessageResult.RATE_LIMITED);
        }

        StaffMessagePayload payload = payload(channel, senderId, senderName, cleanMessage);
        this.historyRepository.record(
            senderId,
            senderName,
            channel,
            this.networkService.localServer().nodeId(),
            cleanMessage,
            Instant.ofEpochMilli(payload.timestamp())
        );

        return this.networkService.publish(
            networkChannel(channel),
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(this::toResult);
    }

    private void handleNetworkMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null) {
            return;
        }

        if (staffKind(envelope.kind())) {
            PayloadCodec.decode(message.payload(), StaffMessagePayload.class)
                .ifPresent(this::deliverPayload);
            return;
        }

        if (envelope.kind() == PayloadKind.STAFF_TRANSFER) {
            PayloadCodec.decode(message.payload(), StaffTransferPayload.class)
                .ifPresent(this::deliverTransferPayload);
        }
    }

    private void deliverPayload(StaffMessagePayload payload) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> deliver(payload));
    }

    private void deliverTransferPayload(StaffTransferPayload payload) {
        deliverTransferLocal(payload);
    }

    public void deliverTransferLocal(StaffTransferPayload payload) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> deliverTransfer(payload));
    }

    private void deliver(StaffMessagePayload payload) {
        StaffChannel channel = staffChannel(payload.kind());
        String permission = this.policy.receivePermission(channel);
        Component component = this.renderer.render(
            channel,
            serverName(payload.sourceServerId()),
            payload.senderName(),
            payload.prefix(),
            payload.suffix(),
            payload.message()
        );

        sendToReceivers(component, permission);
    }

    private void deliverTransfer(StaffTransferPayload payload) {
        Component component = this.renderer.simple(
            this.settings.get().channels().staffTransferFormat(),
            Map.of(
                "player",
                payload.playerName(),
                "from",
                serverName(payload.fromServerId()),
                "to",
                serverName(payload.toServerId())
            )
        );

        sendToTransferReceivers(component);
    }

    private void sendToReceivers(Component component, String permission) {
        LegacyText.send(Bukkit.getConsoleSender(), component);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (canReceive(player, permission)) {
                LegacyText.send(player, component);
            }
        }
    }


    private void sendToTransferReceivers(Component component) {
        LegacyText.send(Bukkit.getConsoleSender(), component);
        String staffPermission = this.settings.get().commands().receiveStaffPermission();
        String alertPermission = this.settings.get().commands().receiveAlertPermission();
        String adminPermission = this.settings.get().commands().receiveAdminPermission();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (canReceive(player, staffPermission)
                || canReceive(player, alertPermission)
                || canReceive(player, adminPermission)) {
                LegacyText.send(player, component);
            }
        }
    }

    public void sendLocal(CommandSender sender, String template) {
        LegacyText.send(sender, this.renderer.simple(template));
    }

    public void sendLocal(
        CommandSender sender,
        String template,
        Map<String, String> replacements
    ) {
        LegacyText.send(sender, this.renderer.simple(template, replacements));
    }

    public String serverDisplayName(String serverId) {
        return serverName(serverId);
    }

    private boolean canReceive(Player player, String permission) {
        return permission == null
            || permission.isBlank()
            || player.hasPermission(permission)
            || player.isOp();
    }

    private StaffMessagePayload payload(
        StaffChannel channel,
        UUID senderId,
        String senderName,
        String message
    ) {
        String prefix = this.luckPerms.prefix(senderId).orElse("");
        String suffix = this.luckPerms.suffix(senderId).orElse("");

        return new StaffMessagePayload(
            payloadKind(channel),
            UUID.randomUUID().toString(),
            senderId.toString(),
            senderName,
            sourceServerId(senderId),
            prefix,
            suffix,
            message,
            System.currentTimeMillis()
        );
    }


    private String sourceServerId(UUID senderId) {
        return PlayerCore.getInstance().players().onlinePlayers()
            .stream()
            .filter(snapshot -> snapshot.uniqueId().equals(senderId))
            .map(NetworkPlayerSnapshot::serverId)
            .findFirst()
            .orElseGet(() -> this.networkService.localServer().nodeId());
    }

    private boolean rateLimit(StaffChannel channel, UUID senderId) {
        return this.frequencyService.allow(
            senderId,
            channel == StaffChannel.HELPOP ? FrequencyType.STAFF_ALERT : FrequencyType.COMMAND,
            this.policy.rateLimit(channel)
        );
    }

    private String cleanMessage(String input) {
        String value = input == null ? "" : input.trim();
        int maxLength = this.policy.maxMessageLength();

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }

    private StaffMessageResult toResult(NetworkPublishResult result) {
        if (result == NetworkPublishResult.REJECTED || result == NetworkPublishResult.FAILED) {
            return StaffMessageResult.TRANSPORT_UNAVAILABLE;
        }

        return StaffMessageResult.SENT;
    }

    private boolean staffKind(PayloadKind kind) {
        return kind == PayloadKind.STAFF_CHAT
            || kind == PayloadKind.ADMIN_CHAT
            || kind == PayloadKind.HELPOP;
    }

    private String serverName(String serverId) {
        return this.serverService.findServer(serverId)
            .map(server -> server.displayName())
            .orElse(serverId);
    }

    private NetworkChannel networkChannel(StaffChannel channel) {
        return switch (channel) {
            case STAFF -> NetworkChannel.STAFF_CHAT;
            case ADMIN -> NetworkChannel.ADMIN_CHAT;
            case HELPOP -> NetworkChannel.STAFF_ALERT;
        };
    }

    private PayloadKind payloadKind(StaffChannel channel) {
        return switch (channel) {
            case STAFF -> PayloadKind.STAFF_CHAT;
            case ADMIN -> PayloadKind.ADMIN_CHAT;
            case HELPOP -> PayloadKind.HELPOP;
        };
    }

    private StaffChannel staffChannel(PayloadKind kind) {
        return switch (kind) {
            case ADMIN_CHAT -> StaffChannel.ADMIN;
            case HELPOP -> StaffChannel.HELPOP;
            default -> StaffChannel.STAFF;
        };
    }

    private CompletableFuture<StaffMessageResult> completed(StaffMessageResult result) {
        return CompletableFuture.completedFuture(result);
    }
}
