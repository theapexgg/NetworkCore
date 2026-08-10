package ir.naiolix.networkcore.velocity.configuration.resolver;

import ir.naiolix.networkcore.api.server.ServerIdentity;
import ir.naiolix.networkcore.api.server.ServerRole;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.common.network.RedisBusTuning;
import ir.naiolix.networkcore.velocity.configuration.files.VelocityNetworkFile;
import ir.naiolix.networkcore.velocity.configuration.files.VelocityPlayerFile;
import ir.naiolix.networkcore.velocity.configuration.files.VelocitySettingsFile;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocityPlayerSettings;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocityRuntimeSettings;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocitySettings;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocityServerNotifySettings;

import java.time.Duration;
import java.util.Map;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class VelocitySettingsResolver {

    public VelocitySettings resolve() {
        ServerIdentity identity = new ServerIdentity(
            VelocityNetworkFile.SERVER.ID,
            VelocityNetworkFile.SERVER.DISPLAY_NAME,
            ServerRole.PROXY,
            VelocityNetworkFile.SERVER.PUBLICLY_VISIBLE
        );
        RedisBusSettings redisBus = redisBus(identity);
        VelocityRuntimeSettings runtime = runtime();
        VelocityPlayerSettings player = player();
        VelocityServerNotifySettings serverNotify = serverNotify();

        return new VelocitySettings(redisBus, runtime, player, serverNotify);
    }

    private RedisBusSettings redisBus(ServerIdentity identity) {
        RedisBusTuning tuning = new RedisBusTuning(
            VelocityNetworkFile.TRANSPORT.OUTBOUND_QUEUE_CAPACITY,
            VelocityNetworkFile.TRANSPORT.DEDUPLICATION_CAPACITY,
            Duration.ofMillis(VelocityNetworkFile.TRANSPORT.DEDUPLICATION_TTL_MS),
            Duration.ofMillis(VelocityNetworkFile.TRANSPORT.RECONNECT_DELAY_MS)
        );

        return new RedisBusSettings(
            VelocitySettingsFile.REDIS.URI,
            VelocityNetworkFile.TRANSPORT.NAMESPACE,
            VelocityNetworkFile.TRANSPORT.SECURITY_SECRET,
            VelocityNetworkFile.TRANSPORT.PROTOCOL_VERSION,
            identity,
            tuning
        );
    }

    private VelocityRuntimeSettings runtime() {
        return new VelocityRuntimeSettings(
            VelocitySettingsFile.RUNTIME.WORKER_THREADS,
            VelocitySettingsFile.RUNTIME.WORKER_QUEUE_CAPACITY,
            VelocitySettingsFile.RUNTIME.SCHEDULER_THREADS,
            Duration.ofMillis(VelocitySettingsFile.RUNTIME.SHUTDOWN_TIMEOUT_MS)
        );
    }

    private VelocityPlayerSettings player() {
        Set<String> hidden = VelocityPlayerFile.NETWORK.HIDDEN_SERVERS.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .collect(Collectors.toUnmodifiableSet());

        return new VelocityPlayerSettings(
            hidden,
            displayNames(),
            VelocityPlayerFile.NETWORK.HIDDEN_BYPASS_PERMISSION,
            VelocityPlayerFile.NETWORK.STAFF_TRANSFER_ALERT_PERMISSION,
            permissionList(VelocityPlayerFile.NETWORK.STAFF_TRANSFER_RECEIVE_PERMISSIONS),
            Duration.ofMillis(VelocityPlayerFile.NETWORK.HEARTBEAT_INTERVAL_MS)
        );
    }
    private List<String> permissionList(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }

    private VelocityServerNotifySettings serverNotify() {
        return new VelocityServerNotifySettings(
            VelocityNetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_ENABLED,
            permissionList(
                VelocityNetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_RECEIVE_PERMISSIONS
            ),
            Duration.ofMillis(
                VelocityNetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_PING_INTERVAL_MS
            ),
            VelocityNetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_PING_WATCHER,
            VelocityNetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_NOTIFY_INITIAL_STATE
        );
    }

    private Map<String, String> displayNames() {
        return VelocityPlayerFile.NETWORK.SERVER_DISPLAY_NAMES.stream()
            .filter(value -> value != null && value.contains("="))
            .map(String::trim)
            .collect(Collectors.toUnmodifiableMap(
                value -> value.substring(0, value.indexOf('=')).trim(),
                value -> value.substring(value.indexOf('=') + 1).trim()
            ));
    }

}
