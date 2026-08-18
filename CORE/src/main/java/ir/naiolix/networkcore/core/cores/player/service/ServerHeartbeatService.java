package ir.naiolix.networkcore.core.cores.player.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.server.ServerIdentity;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.ServerHeartbeatPayload;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.cache.PlayerPresenceCache;
import ir.naiolix.networkcore.util.performance.SparkTpsProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Optional;
import java.util.function.Supplier;

public final class ServerHeartbeatService {

    private final NetworkCorePlugin plugin;
    private final NetworkService networkService;
    private final PlayerPresenceCache presenceCache;
    private final Supplier<PlayerSettings> settings;
    private final SparkTpsProvider sparkTps;
    private BukkitTask task;

    public ServerHeartbeatService(
        NetworkCorePlugin plugin,
        NetworkService networkService,
        PlayerPresenceCache presenceCache,
        Supplier<PlayerSettings> settings
    ) {
        this.plugin = plugin;
        this.networkService = networkService;
        this.presenceCache = presenceCache;
        this.settings = settings;
        this.sparkTps = new SparkTpsProvider();
        this.task = null;
    }

    public void start() {
        long ticks = Math.max(20L, settings().network().heartbeatInterval().toMillis() / 50L);
        this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this::publish, ticks, ticks);
    }

    public void stop() {
        BukkitTask current = this.task;
        this.task = null;

        if (current != null) {
            current.cancel();
        }
    }

    private void publish() {
        this.presenceCache.prune(settings().network().playerCacheTtl());
        ServerIdentity identity = this.networkService.localServer();
        String serverId = resolvedVelocityServerId().orElse(identity.nodeId());
        ServerHeartbeatPayload payload = new ServerHeartbeatPayload(
            PayloadKind.SERVER_HEARTBEAT,
            serverId,
            serverId,
            identity.role().name(),
            identity.publiclyVisible(),
            Bukkit.getOnlinePlayers().size(),
            this.sparkTps.currentTps().orElse(0.0D),
            System.currentTimeMillis(),
            "PAPER"
        );
        this.networkService.publish(
            NetworkChannel.HEARTBEAT,
            NetworkMessageType.HEARTBEAT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private Optional<String> resolvedVelocityServerId() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Optional<NetworkPlayerSnapshot> snapshot = this.presenceCache.find(
                player.getUniqueId()
            );

            if (snapshot.isPresent() && !unknown(snapshot.get().serverId())) {
                return Optional.of(snapshot.get().serverId());
            }
        }

        return Optional.empty();
    }

    private boolean unknown(String serverId) {
        return serverId == null || serverId.isBlank() || serverId.equalsIgnoreCase("unknown");
    }

    private PlayerSettings settings() {
        return this.settings.get();
    }
}
