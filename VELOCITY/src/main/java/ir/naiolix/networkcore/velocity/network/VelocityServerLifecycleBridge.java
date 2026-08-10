package ir.naiolix.networkcore.velocity.network;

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
import ir.naiolix.networkcore.common.payload.ServerLifecyclePayload;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocitySettings;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class VelocityServerLifecycleBridge {

    private static final String SOURCE_PAPER = "PAPER";
    private static final String SOURCE_PING = "VELOCITY_PING";
    private static final String SOURCE_BRIDGE = "VELOCITY_BRIDGE";

    private final ProxyServer proxy;
    private final Object plugin;
    private final DefaultNetworkService networkService;
    private final Supplier<VelocitySettings> settings;
    private final VelocityLogger logger;
    private final Map<String, Boolean> availability;
    private final Map<String, String> aliases;
    private NetworkSubscription subscription;
    private ScheduledTask pingTask;

    public VelocityServerLifecycleBridge(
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
        this.availability = new ConcurrentHashMap<>();
        this.aliases = new ConcurrentHashMap<>();
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.CONTROL,
            this::handleControl
        );
        startPingWatcher();
    }

    public void reload() {
        ScheduledTask current = this.pingTask;
        this.pingTask = null;

        if (current != null) {
            current.cancel();
        }

        startPingWatcher();
    }

    public void stop() {
        ScheduledTask current = this.pingTask;
        this.pingTask = null;

        if (current != null) {
            current.cancel();
        }

        if (this.subscription != null) {
            this.subscription.close();
            this.subscription = null;
        }

        this.availability.clear();
        this.aliases.clear();
    }

    private void handleControl(NetworkMessage message) {
        if (!this.settings.get().serverNotify().enabled()) {
            return;
        }

        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.SERVER_LIFECYCLE) {
            return;
        }

        PayloadCodec.decode(message.payload(), ServerLifecyclePayload.class)
            .ifPresent(this::handleLifecycle);
    }

    private void handleLifecycle(ServerLifecyclePayload payload) {
        String source = normalized(payload.source());

        if (SOURCE_PING.equals(source) || SOURCE_BRIDGE.equals(source)) {
            return;
        }

        String status = normalized(payload.status());

        if (status.isBlank()) {
            return;
        }

        Optional<String> canonical = canonicalServerId(payload);

        if (canonical.isEmpty()) {
            this.logger.warning(
                "Ignored lifecycle event from unknown backend {} ({}) with status {}.",
                payload.serverId(),
                payload.displayName(),
                payload.status()
            );
            return;
        }

        String serverId = canonical.get();
        boolean online = onlineStatus(status);
        this.availability.put(normalized(serverId), online);
        this.aliases.put(normalized(payload.serverId()), serverId);
        this.aliases.put(normalized(payload.displayName()), serverId);
        ServerLifecyclePayload forwarded = new ServerLifecyclePayload(
            PayloadKind.SERVER_LIFECYCLE,
            serverId,
            displayName(serverId),
            payload.status(),
            SOURCE_BRIDGE,
            payload.timestamp()
        );
        publishLifecycleNotify(forwarded);
        sendNotify(forwarded);
    }

    private void startPingWatcher() {
        if (!this.settings.get().serverNotify().enabled()
            || !this.settings.get().serverNotify().pingWatcher()) {
            return;
        }

        pingRegisteredServers();
        Duration interval = this.settings.get().serverNotify().pingInterval();
        this.pingTask = this.proxy.getScheduler()
            .buildTask(this.plugin, this::pingRegisteredServers)
            .repeat(interval.toMillis(), TimeUnit.MILLISECONDS)
            .schedule();
    }

    private void pingRegisteredServers() {
        for (RegisteredServer server : this.proxy.getAllServers()) {
            ping(server);
        }
    }

    private void ping(RegisteredServer server) {
        String serverId = server.getServerInfo().getName();
        server.ping().whenComplete((ping, throwable) -> {
            boolean online = throwable == null;
            handlePingResult(serverId, online);
        });
    }

    private void handlePingResult(String serverId, boolean online) {
        String normalized = normalized(serverId);
        Boolean previous = this.availability.put(normalized, online);

        if (previous == null) {
            if (this.settings.get().serverNotify().notifyInitialState()) {
                sendPingNotify(serverId, online ? "STARTED" : "STOPPED");
            }
            return;
        }

        if (previous.booleanValue() == online) {
            return;
        }

        sendPingNotify(serverId, online ? "STARTED" : "STOPPED");
    }

    private void sendPingNotify(String serverId, String status) {
        ServerLifecyclePayload payload = new ServerLifecyclePayload(
            PayloadKind.SERVER_LIFECYCLE,
            serverId,
            displayName(serverId),
            status,
            SOURCE_PING,
            System.currentTimeMillis()
        );
        publishLifecycleNotify(payload);
        sendNotify(payload);
    }

    private void publishLifecycleNotify(ServerLifecyclePayload payload) {
        this.networkService.publish(
            NetworkChannel.CONTROL,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private Optional<String> canonicalServerId(ServerLifecyclePayload payload) {
        String rawId = normalized(payload.serverId());
        String rawDisplay = normalized(payload.displayName());

        Optional<String> direct = registered(rawId);

        if (direct.isPresent()) {
            return direct;
        }

        direct = registered(rawDisplay);

        if (direct.isPresent()) {
            return direct;
        }

        String known = this.aliases.get(rawId);

        if (known != null && this.proxy.getServer(known).isPresent()) {
            return Optional.of(known);
        }

        known = this.aliases.get(rawDisplay);

        if (known != null && this.proxy.getServer(known).isPresent()) {
            return Optional.of(known);
        }

        return inferSingleTransitionTarget(normalized(payload.status()));
    }

    private Optional<String> registered(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        return this.proxy.getAllServers()
            .stream()
            .map(server -> server.getServerInfo().getName())
            .filter(name -> name.equalsIgnoreCase(value))
            .findFirst();
    }

    private Optional<String> inferSingleTransitionTarget(String status) {
        boolean wantsOnline = onlineStatus(status);
        java.util.List<String> candidates = this.proxy.getAllServers()
            .stream()
            .map(server -> server.getServerInfo().getName())
            .filter(name -> {
                Boolean known = this.availability.get(normalized(name));
                return known != null && known.booleanValue() != wantsOnline;
            })
            .toList();

        if (candidates.size() == 1) {
            return Optional.of(candidates.get(0));
        }

        return Optional.empty();
    }

    private void sendNotify(ServerLifecyclePayload payload) {
        if (!this.settings.get().serverNotify().enabled()) {
            return;
        }

        Component component = component(payload);

        for (Player player : this.proxy.getAllPlayers()) {
            if (canReceive(player)) {
                player.sendMessage(component);
            }
        }
    }

    private Component component(ServerLifecyclePayload payload) {
        String status = normalized(payload.status());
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
        String source = SOURCE_PAPER.equals(normalized(payload.source()))
            ? "backend"
            : "velocity";
        String message = "<gray>[</gray><aqua><bold>SERVER</bold></aqua><gray>]</gray> "
            + "<yellow>" + safe(displayName(payload.serverId(), payload.displayName()))
            + "</yellow> <gray>is</gray> <" + color + ">" + label + "</" + color + ">"
            + " <dark_gray>(" + source + ")</dark_gray><gray>.</gray>";
        return MiniMessage.miniMessage().deserialize(message);
    }

    private boolean canReceive(Player player) {
        return this.settings.get().serverNotify().receivePermissions()
            .stream()
            .anyMatch(player::hasPermission);
    }

    private boolean onlineStatus(String status) {
        return switch (status) {
            case "STARTING", "STARTED", "RELOADING", "RELOADED" -> true;
            default -> false;
        };
    }

    private String displayName(String serverId) {
        return displayName(serverId, null);
    }

    private String displayName(String serverId, String supplied) {
        if (supplied != null && !supplied.isBlank()) {
            return supplied;
        }

        Map<String, String> displayNames = this.settings.get().player().serverDisplayNames();
        String configured = displayNames.get(serverId);

        if (configured != null && !configured.isBlank()) {
            return configured;
        }

        String normalized = serverId.toLowerCase(Locale.ROOT);
        Optional<String> matched = displayNames.entrySet()
            .stream()
            .filter(entry -> entry.getKey().toLowerCase(Locale.ROOT).equals(normalized))
            .map(Map.Entry::getValue)
            .findFirst();
        return matched.orElse(serverId);
    }

    private String normalized(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
