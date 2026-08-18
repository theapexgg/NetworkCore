package ir.naiolix.networkcore.core.cores.network.service;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.ServerLifecyclePayload;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.configuration.settings.NetworkSettings;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class NetworkLifecycleNotifier {

    private final CoreContext context;
    private final DefaultNetworkService networkService;
    private final Supplier<NetworkSettings> settings;
    private final String localServerId;
    private final Set<String> recent;
    private NetworkSubscription subscription;

    public NetworkLifecycleNotifier(
        CoreContext context,
        DefaultNetworkService networkService,
        Supplier<NetworkSettings> settings,
        String localServerId
    ) {
        this.context = Objects.requireNonNull(context, "context");
        this.networkService = Objects.requireNonNull(networkService, "networkService");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.localServerId = normalize(localServerId);
        this.recent = ConcurrentHashMap.newKeySet();
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.CONTROL,
            this::handleControl
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.recent.clear();
    }

    private void handleControl(NetworkMessage message) {
        NetworkSettings current = this.settings.get();

        if (current == null || !current.lifecycleNotify().enabled()) {
            return;
        }

        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.SERVER_LIFECYCLE) {
            return;
        }

        PayloadCodec.decode(message.payload(), ServerLifecyclePayload.class)
            .ifPresent(payload -> handleLifecycle(current, payload));
    }

    private void handleLifecycle(NetworkSettings current, ServerLifecyclePayload payload) {
        String serverId = normalize(payload.serverId());
        String status = normalize(payload.status());

        if (serverId.isBlank() || status.isBlank()) {
            return;
        }

        String source = normalize(payload.source());

        if ("PAPER".equals(source)) {
            return;
        }

        if (!current.lifecycleNotify().notifyLocalServer() && serverId.equals(this.localServerId)) {
            return;
        }

        String dedupeKey = serverId + ':' + status + ':' + (payload.timestamp() / 1500L);

        if (!this.recent.add(dedupeKey)) {
            return;
        }

        Bukkit.getScheduler().runTask(this.context.plugin(), () -> send(current, payload));
        Bukkit.getScheduler().runTaskLater(
            this.context.plugin(),
            () -> this.recent.remove(dedupeKey),
            60L
        );
    }

    private void send(NetworkSettings current, ServerLifecyclePayload payload) {
        Component component = component(payload);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (canReceive(current, player)) {
                LegacyText.send(player, component);
            }
        }
    }

    private boolean canReceive(NetworkSettings current, Player player) {
        return current.lifecycleNotify().receivePermissions()
            .stream()
            .anyMatch(player::hasPermission);
    }

    private Component component(ServerLifecyclePayload payload) {
        String status = normalize(payload.status());
        String label = switch (status) {
            case "STARTING" -> "starting";
            case "STARTED" -> "started";
            case "STOPPING" -> "stopping";
            case "STOPPED" -> "stopped";
            case "RELOADING" -> "reloading";
            case "RELOADED" -> "reloaded";
            default -> status.toLowerCase(Locale.ROOT);
        };
        String color = switch (status) {
            case "STARTED", "RELOADED" -> "green";
            case "STOPPED" -> "red";
            case "STOPPING" -> "gold";
            case "RELOADING", "STARTING" -> "yellow";
            default -> "white";
        };
        String server = displayName(payload.serverId(), payload.displayName());
        String source = normalize(payload.source()).equals("VELOCITY_PING")
            ? "proxy"
            : "backend";
        String message = "<gray>[</gray><aqua><bold>SERVER</bold></aqua><gray>]</gray> "
            + "<yellow>" + safe(server) + "</yellow> <gray>is</gray> "
            + "<" + color + ">" + label + "</" + color + ">"
            + " <dark_gray>(" + source + ")</dark_gray><gray>.</gray>";
        return MiniMessage.miniMessage().deserialize(message);
    }

    private String displayName(String serverId, String supplied) {
        if (supplied != null && !supplied.isBlank()) {
            return supplied;
        }

        return serverId == null ? "server" : serverId;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
