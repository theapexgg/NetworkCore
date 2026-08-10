package ir.naiolix.networkcore.core.cores.network;

import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.common.payload.ServerLifecyclePayload;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.common.network.RedisNetworkBus;
import ir.naiolix.networkcore.configuration.settings.NetworkSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import ir.naiolix.networkcore.core.cores.network.service.NetworkLifecycleNotifier;

public final class NetworkCore extends Core {

    private static NetworkCore instance;

    private RedisNetworkBus bus;
    private DefaultNetworkService service;
    private RedisBusSettings activeSettings;
    private NetworkLifecycleNotifier lifecycleNotifier;

    public NetworkCore(CoreContext context) {
        super("network", context);
        instance = this;
    }

    public static NetworkCore getInstance() {
        NetworkCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Network core has not been initialized.");
        }

        return current;
    }

    public RedisBusSettings busSettings() {
        RedisBusSettings current = this.activeSettings;
        if (current == null) {
            throw new IllegalStateException("Network core bus settings are not available.");
        }
        return current;
    }

    @Override
    public CoreLoadResult load() {
        NetworkSettings networkSettings = context().configuration().networkSettings();
        RedisBusSettings busSettings = networkSettings.bus();
        CoreNetworkTransportLogger transportLogger = new CoreNetworkTransportLogger(
            context().logger()
        );

        warnForDefaultSecret(busSettings);
        this.activeSettings = busSettings;
        this.bus = new RedisNetworkBus(
            busSettings,
            context().executor(),
            transportLogger
        );
        this.service = new DefaultNetworkService(this.bus);
        this.bus.start();
        this.lifecycleNotifier = new NetworkLifecycleNotifier(
            context(),
            this.service,
            () -> context().configuration().networkSettings(),
            busSettings.localIdentity().nodeId()
        );
        this.lifecycleNotifier.start();
        publishLifecycle("STARTING");

        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        NetworkSettings networkSettings = context().configuration().networkSettings();
        RedisBusSettings updated = networkSettings.bus();

        if (connectionSettingsChanged(this.activeSettings, updated)) {
            context().logger().warning(
                "Network connection settings changed and require a restart to apply."
            );
        }

        publishLifecycle("RELOADING");
        this.bus.reconfigure(updated.tuning());
        publishLifecycle("RELOADED");
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        publishLifecycle("STOPPED");
        NetworkLifecycleNotifier currentNotifier = this.lifecycleNotifier;
        this.lifecycleNotifier = null;

        if (currentNotifier != null) {
            currentNotifier.stop();
        }

        RedisNetworkBus currentBus = this.bus;
        this.bus = null;
        this.service = null;

        if (currentBus != null) {
            currentBus.stop();
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public void publishLifecycle(String status) {
        DefaultNetworkService current = this.service;

        if (current == null || !current.transportReady()) {
            return;
        }

        ServerLifecyclePayload payload = new ServerLifecyclePayload(
            PayloadKind.SERVER_LIFECYCLE,
            this.activeSettings.localIdentity().nodeId(),
            this.activeSettings.localIdentity().displayName(),
            status,
            "PAPER",
            System.currentTimeMillis()
        );
        var result = current.publish(
            NetworkChannel.CONTROL,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );

        if ("STOPPING".equals(status) || "STOPPED".equals(status)) {
            try {
                result.toCompletableFuture().get(750L, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException | java.util.concurrent.ExecutionException exception) {
            } catch (java.util.concurrent.TimeoutException exception) {
            }
        }
    }

    public NetworkService service() {
        DefaultNetworkService current = this.service;

        if (current == null) {
            throw new IllegalStateException("Network service is not available.");
        }

        return current;
    }

    private void warnForDefaultSecret(RedisBusSettings settings) {
        if (settings.securitySecret().equals("change-this-network-secret")) {
            context().logger().warning(
                "Redis transport is using the default security secret. Change it on every node."
            );
        }
    }

    private boolean connectionSettingsChanged(
        RedisBusSettings before,
        RedisBusSettings after
    ) {
        return !before.redisUri().equals(after.redisUri())
            || !before.namespace().equals(after.namespace())
            || !before.securitySecret().equals(after.securitySecret())
            || before.protocolVersion() != after.protocolVersion()
            || !before.localIdentity().equals(after.localIdentity());
    }
}
