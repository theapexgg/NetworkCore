package ir.naiolix.networkcore.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import ir.naiolix.networkcore.api.NetworkCoreAPI;
import ir.naiolix.networkcore.api.NetworkCoreServices;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.common.network.RedisNetworkBus;
import ir.naiolix.networkcore.common.punishment.BlacklistRedisStore;
import ir.naiolix.networkcore.velocity.configuration.VelocityConfigurationManager;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocitySettings;
import ir.naiolix.networkcore.velocity.hook.VelocityLuckPermsHook;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import ir.naiolix.networkcore.velocity.maintenance.VelocityMaintenanceBridge;
import ir.naiolix.networkcore.velocity.network.VelocityNetworkTransportLogger;
import ir.naiolix.networkcore.velocity.network.VelocityPlayerNetworkBridge;
import ir.naiolix.networkcore.velocity.network.VelocityServerLifecycleBridge;
import ir.naiolix.networkcore.velocity.punishment.VelocityPunishmentBridge;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(
    id = "networkcore",
    name = "NetworkCore",
    version = "1.0-Beta",
    authors = {"Naiolix"},
    dependencies = {
        @Dependency(id = "luckperms"),
        @Dependency(id = "viaversion", optional = true),
        @Dependency(id = "viabackwards", optional = true),
        @Dependency(id = "viarewind", optional = true)
    }
)
public final class NetworkCoreVelocityPlugin {

    private static NetworkCoreVelocityPlugin instance;

    private final ProxyServer proxy;
    private final Path dataDirectory;
    private final VelocityLogger logger;
    private VelocityConfigurationManager configurationManager;
    private VelocityLuckPermsHook luckPermsHook;
    private TaskExecutor executor;
    private RedisNetworkBus networkBus;
    private VelocityPlayerNetworkBridge playerNetworkBridge;
    private VelocityPunishmentBridge punishmentBridge;
    private BlacklistRedisStore blacklistStore;
    private VelocityMaintenanceBridge maintenanceBridge;
    private VelocityServerLifecycleBridge serverLifecycleBridge;
    private NetworkCoreServices apiServices;

    @Inject
    public NetworkCoreVelocityPlugin(
        ProxyServer proxy,
        Logger logger,
        @DataDirectory Path dataDirectory
    ) {
        instance = this;
        this.proxy = proxy;
        this.dataDirectory = dataDirectory;
        this.logger = new VelocityLogger(logger);
    }

    public static NetworkCoreVelocityPlugin getInstance() {
        NetworkCoreVelocityPlugin current = instance;

        if (current == null) {
            throw new IllegalStateException("NetworkCore Velocity is not initialized.");
        }

        return current;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        try {
            initializeRuntime();
            this.logger.info("NetworkCore Velocity foundation enabled.");
        } catch (RuntimeException exception) {
            this.logger.error("NetworkCore Velocity failed to initialize.");
            this.logger.print(exception);
            shutdownRuntime();
            throw exception;
        }
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        shutdownRuntime();
        instance = null;
    }

    public void reload() {
        VelocitySettings previous = this.configurationManager.settings();
        this.configurationManager.reload();
        VelocitySettings updated = this.configurationManager.settings();

        if (!sameConnectionSettings(previous.redisBus(), updated.redisBus())) {
            this.logger.warning(
                "Redis connection settings changed and require a proxy restart to apply."
            );
        }

        if (!previous.runtime().equals(updated.runtime())) {
            this.logger.warning("Executor settings changed and require a proxy restart to apply.");
        }

        if (!previous.serverNotify().equals(updated.serverNotify())
            && this.serverLifecycleBridge != null) {
            this.serverLifecycleBridge.reload();
        }

        this.networkBus.reconfigure(updated.redisBus().tuning());
    }

    private void initializeRuntime() {
        this.configurationManager = new VelocityConfigurationManager(this.dataDirectory);
        this.configurationManager.load();
        VelocitySettings settings = this.configurationManager.settings();

        this.executor = new TaskExecutor(
            "NetworkCore-Velocity",
            settings.runtime().workerThreads(),
            settings.runtime().workerQueueCapacity(),
            settings.runtime().schedulerThreads()
        );
        this.luckPermsHook = new VelocityLuckPermsHook();
        this.luckPermsHook.load();
        warnForDefaultSecret(settings.redisBus());
        this.networkBus = new RedisNetworkBus(
            settings.redisBus(),
            this.executor,
            new VelocityNetworkTransportLogger(this.logger)
        );
        this.networkBus.start();

        DefaultNetworkService networkService = new DefaultNetworkService(this.networkBus);
        this.playerNetworkBridge = new VelocityPlayerNetworkBridge(
            this.proxy,
            this,
            networkService,
            this.configurationManager::settings,
            this.logger
        );
        this.proxy.getEventManager().register(this, this.playerNetworkBridge);
        this.playerNetworkBridge.start();
        this.blacklistStore = openBlacklistStore(settings.redisBus());
        this.punishmentBridge = new VelocityPunishmentBridge(
            this.proxy,
            networkService,
            this.logger,
            this.blacklistStore
        );
        this.proxy.getEventManager().register(this, this.punishmentBridge);
        this.punishmentBridge.start();
        this.maintenanceBridge = new VelocityMaintenanceBridge(networkService);
        this.proxy.getEventManager().register(this, this.maintenanceBridge);
        this.maintenanceBridge.start();
        this.serverLifecycleBridge = new VelocityServerLifecycleBridge(
            this.proxy,
            this,
            networkService,
            this.configurationManager::settings,
            this.logger
        );
        this.serverLifecycleBridge.start();
        this.apiServices = new NetworkCoreServices(networkService);
        NetworkCoreAPI.install(this.apiServices);
    }

    private void shutdownRuntime() {
        NetworkCoreServices services = this.apiServices;
        this.apiServices = null;

        if (services != null) {
            NetworkCoreAPI.uninstall(services);
        }

        if (this.serverLifecycleBridge != null) {
            this.serverLifecycleBridge.stop();
            this.serverLifecycleBridge = null;
        }

        if (this.maintenanceBridge != null) {
            this.maintenanceBridge.stop();
            this.maintenanceBridge = null;
        }

        if (this.punishmentBridge != null) {
            this.punishmentBridge.stop();
            this.punishmentBridge = null;
        }

        if (this.blacklistStore != null) {
            this.blacklistStore.close();
            this.blacklistStore = null;
        }

        if (this.playerNetworkBridge != null) {
            this.playerNetworkBridge.stop();
            this.playerNetworkBridge = null;
        }

        if (this.networkBus != null) {
            this.networkBus.stop();
            this.networkBus = null;
        }

        if (this.luckPermsHook != null) {
            this.luckPermsHook.shutdown();
            this.luckPermsHook = null;
        }

        if (this.executor != null) {
            VelocitySettings settings = this.configurationManager == null
                ? null
                : this.configurationManager.settings();

            if (settings != null) {
                this.executor.shutdown(settings.runtime().shutdownTimeout());
            }

            this.executor = null;
        }
    }

    private void warnForDefaultSecret(RedisBusSettings settings) {
        if (settings.securitySecret().equals("change-this-network-secret")) {
            this.logger.warning(
                "Redis transport is using the default security secret. Change it on every node."
            );
        }
    }

    private BlacklistRedisStore openBlacklistStore(RedisBusSettings bus) {
        try {
            return new BlacklistRedisStore(bus.redisUri(), bus.namespace());
        } catch (RuntimeException exception) {
            this.logger.warning("Could not open the Redis blacklist index. Proxy kicks will stay RAM-only.");
            return null;
        }
    }

    private boolean sameConnectionSettings(RedisBusSettings first, RedisBusSettings second) {
        return first.redisUri().equals(second.redisUri())
            && first.namespace().equals(second.namespace())
            && first.securitySecret().equals(second.securitySecret())
            && first.protocolVersion() == second.protocolVersion()
            && first.localIdentity().equals(second.localIdentity());
    }
}
