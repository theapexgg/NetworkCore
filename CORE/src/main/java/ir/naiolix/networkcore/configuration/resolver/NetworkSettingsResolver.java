package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.api.server.ServerIdentity;
import ir.naiolix.networkcore.api.server.ServerRole;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.common.network.RedisBusTuning;
import ir.naiolix.networkcore.configuration.files.NetworkFile;
import ir.naiolix.networkcore.configuration.files.SettingsFile;
import ir.naiolix.networkcore.configuration.settings.GlobalSettings;
import ir.naiolix.networkcore.configuration.settings.NetworkMessages;
import ir.naiolix.networkcore.configuration.settings.NetworkSettings;
import ir.naiolix.networkcore.configuration.settings.NetworkLifecycleNotifySettings;

import java.io.File;
import java.time.Duration;

public final class NetworkSettingsResolver {

    private final ComponentResolver componentResolver;
    private final File serverFolder;

    public NetworkSettingsResolver(ComponentResolver componentResolver, File serverFolder) {
        this.componentResolver = componentResolver;
        this.serverFolder = serverFolder;
    }

    public NetworkSettings resolve(GlobalSettings globalSettings) {
        String nodeId = identityValue(NetworkFile.SERVER.ID);
        ServerIdentity identity = new ServerIdentity(
            nodeId,
            displayValue(NetworkFile.SERVER.DISPLAY_NAME, nodeId),
            ServerRole.BACKEND,
            NetworkFile.SERVER.PUBLICLY_VISIBLE
        );
        RedisBusTuning tuning = new RedisBusTuning(
            NetworkFile.TRANSPORT.OUTBOUND_QUEUE_CAPACITY,
            NetworkFile.TRANSPORT.DEDUPLICATION_CAPACITY,
            Duration.ofMillis(NetworkFile.TRANSPORT.DEDUPLICATION_TTL_MS),
            Duration.ofMillis(NetworkFile.TRANSPORT.RECONNECT_DELAY_MS)
        );
        RedisBusSettings bus = new RedisBusSettings(
            globalSettings.redis().uri(),
            NetworkFile.TRANSPORT.NAMESPACE,
            NetworkFile.TRANSPORT.SECURITY_SECRET,
            NetworkFile.TRANSPORT.PROTOCOL_VERSION,
            identity,
            tuning
        );
        NetworkMessages messages = new NetworkMessages(
            this.componentResolver.resolvePrefixed(
                SettingsFile.THEME.PREFIX,
                NetworkFile.MESSAGES.TRANSPORT_ONLINE
            ),
            this.componentResolver.resolvePrefixed(
                SettingsFile.THEME.PREFIX,
                NetworkFile.MESSAGES.TRANSPORT_OFFLINE
            )
        );

        NetworkLifecycleNotifySettings lifecycleNotify = new NetworkLifecycleNotifySettings(
            NetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_ENABLED,
            NetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_NOTIFY_LOCAL_SERVER,
            java.util.List.copyOf(
                NetworkFile.NOTIFICATIONS.SERVER_LIFECYCLE_RECEIVE_PERMISSIONS
            )
        );

        return new NetworkSettings(bus, messages, lifecycleNotify);
    }

    private String identityValue(String configured) {
        if (configured != null
            && !configured.isBlank()
            && !configured.equalsIgnoreCase("auto")
            && !legacyPlaceholder(configured)) {
            return configured.trim();
        }

        return autoServerName();
    }

    private String displayValue(String configured, String fallback) {
        if (configured != null
            && !configured.isBlank()
            && !configured.equalsIgnoreCase("auto")
            && !legacyPlaceholder(configured)) {
            return configured.trim();
        }

        return fallback;
    }

    private boolean legacyPlaceholder(String value) {
        String normalized = value.trim().toLowerCase();

        return normalized.equals("hub-01")
            || normalized.equals("hub-02")
            || normalized.equals("kitpvp-01")
            || normalized.equals("kitpvp-02")
            || normalized.equals("dev-01");
    }

    private String autoServerName() {
        if (this.serverFolder == null) {
            return "server";
        }

        File parent = this.serverFolder.getParentFile();

        if (parent != null
            && parent.getName() != null
            && !parent.getName().isBlank()) {
            return parent.getName();
        }

        return "server";
    }
}
