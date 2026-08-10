package ir.naiolix.networkcore.velocity.punishment;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PunishmentUpdatePayload;
import ir.naiolix.networkcore.common.punishment.BlacklistRedisStore;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VelocityPunishmentBridge {

    private final ProxyServer proxy;
    private final DefaultNetworkService networkService;
    private final VelocityLogger logger;
    private final RedisBusSettings busSettings;
    private final Map<UUID, Long> blacklistedPlayers = new ConcurrentHashMap<>();
    private final Map<String, Long> blacklistedIps = new ConcurrentHashMap<>();
    private BlacklistRedisStore blacklistStore;
    private NetworkSubscription subscription;

    public VelocityPunishmentBridge(
        ProxyServer proxy,
        DefaultNetworkService networkService,
        VelocityLogger logger,
        RedisBusSettings busSettings
    ) {
        this.proxy = proxy;
        this.networkService = networkService;
        this.logger = logger;
        this.busSettings = busSettings;
    }

    public void start() {
        this.blacklistStore = new BlacklistRedisStore(
            this.busSettings.redisUri(),
            this.busSettings.namespace()
        );
        hydrate();
        this.subscription = this.networkService.subscribe(
            NetworkChannel.PUNISHMENT,
            this::handlePunishmentMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.blacklistedPlayers.clear();
        this.blacklistedIps.clear();

        if (this.blacklistStore != null) {
            this.blacklistStore.close();
            this.blacklistStore = null;
        }
    }

    @Subscribe
    public void onLogin(LoginEvent event) {
        UUID uniqueId = event.getPlayer().getUniqueId();
        if (isPlayerBlacklisted(uniqueId)) {
            event.setResult(ResultedEvent.ComponentResult.denied(disconnectComponent(
                "You are blacklisted from this network.",
                "Network blacklist"
            )));
            return;
        }

        Optional<InetSocketAddress> address = event.getPlayer().getRemoteAddress() == null
            ? Optional.empty()
            : Optional.of(event.getPlayer().getRemoteAddress());
        if (address.isPresent() && address.get().getAddress() != null) {
            String hash = BlacklistRedisStore.hashIp(address.get().getAddress().getHostAddress());
            if (isIpBlacklisted(hash)) {
                event.setResult(ResultedEvent.ComponentResult.denied(disconnectComponent(
                    "You are blacklisted from this network.",
                    "Network blacklist (IP)"
                )));
            }
        }
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        if (!isPlayerBlacklisted(event.getPlayer().getUniqueId())) {
            return;
        }
        disconnect(event.getPlayer(), "You are blacklisted from this network.");
    }

    private void hydrate() {
        try {
            this.blacklistedPlayers.clear();
            this.blacklistedPlayers.putAll(this.blacklistStore.loadPlayers());
            this.blacklistedIps.clear();
            this.blacklistedIps.putAll(this.blacklistStore.loadIps());
            this.logger.info(
                "Hydrated network blacklist ({} players, {} ips).",
                this.blacklistedPlayers.size(),
                this.blacklistedIps.size()
            );
        } catch (RuntimeException exception) {
            this.logger.error("Failed to hydrate durable network blacklist from Redis.");
            this.logger.print(exception);
        }
    }

    private void handlePunishmentMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.PUNISHMENT_UPDATE) {
            return;
        }

        PayloadCodec.decode(message.payload(), PunishmentUpdatePayload.class)
            .ifPresent(this::handleUpdate);
    }

    private void handleUpdate(PunishmentUpdatePayload payload) {
        if (!"BLACKLIST".equalsIgnoreCase(payload.type())) {
            return;
        }

        boolean ipTarget = payload.targetKey() != null && payload.targetKey().startsWith("ip:");
        Optional<UUID> targetId = uuid(payload.targetId());

        if ("revoked".equalsIgnoreCase(payload.action())) {
            if (ipTarget) {
                String hash = payload.targetKey().substring(3);
                this.blacklistedIps.remove(hash);
                if (this.blacklistStore != null) {
                    this.blacklistStore.removeIpHash(payload.targetKey());
                }
            } else {
                targetId.ifPresent(this.blacklistedPlayers::remove);
                targetId.ifPresent(id -> {
                    if (this.blacklistStore != null) {
                        this.blacklistStore.removePlayer(id);
                    }
                });
            }
            return;
        }

        if (!"created".equalsIgnoreCase(payload.action()) || !payload.active()) {
            return;
        }

        long expiry = expiryMillis(payload.expiresAt());
        if (ipTarget) {
            String hash = payload.targetKey().substring(3);
            this.blacklistedIps.put(hash, expiry);
            if (this.blacklistStore != null) {
                this.blacklistStore.putIpHash(
                    payload.targetKey(),
                    expiry < 0 ? null : java.time.Instant.ofEpochMilli(expiry)
                );
            }
            return;
        }

        if (targetId.isEmpty()) {
            return;
        }

        this.blacklistedPlayers.put(targetId.get(), expiry);
        if (this.blacklistStore != null) {
            this.blacklistStore.putPlayer(
                targetId.get(),
                expiry < 0 ? null : java.time.Instant.ofEpochMilli(expiry)
            );
        }
        this.proxy.getPlayer(targetId.get())
            .ifPresent(player -> disconnect(player, payload));
    }

    private boolean isPlayerBlacklisted(UUID uniqueId) {
        Long expiry = this.blacklistedPlayers.get(uniqueId);
        if (expiry == null) {
            return false;
        }
        if (expiry != -1L && expiry <= System.currentTimeMillis()) {
            this.blacklistedPlayers.remove(uniqueId);
            if (this.blacklistStore != null) {
                this.blacklistStore.removePlayer(uniqueId);
            }
            return false;
        }
        return true;
    }

    private boolean isIpBlacklisted(String hash) {
        Long expiry = this.blacklistedIps.get(hash);
        if (expiry == null) {
            return false;
        }
        if (expiry != -1L && expiry <= System.currentTimeMillis()) {
            this.blacklistedIps.remove(hash);
            if (this.blacklistStore != null) {
                this.blacklistStore.removeIpHash(hash);
            }
            return false;
        }
        return true;
    }

    private long expiryMillis(String expiresAt) {
        if (expiresAt == null || expiresAt.isBlank()) {
            return -1L;
        }
        try {
            return java.time.Instant.parse(expiresAt).toEpochMilli();
        } catch (RuntimeException exception) {
            return -1L;
        }
    }

    private void disconnect(Player player, PunishmentUpdatePayload payload) {
        this.logger.info(
            "Disconnecting {} from proxy after global network blacklist {}.",
            player.getUsername(),
            payload.punishmentId()
        );
        disconnect(player, "You are blacklisted from this network.", payload.reason());
    }

    private void disconnect(Player player, String title) {
        disconnect(player, title, "Network blacklist");
    }

    private void disconnect(Player player, String title, String reason) {
        player.disconnect(disconnectComponent(title, reason));
    }

    private Component disconnectComponent(String title, String reason) {
        return Component.text()
            .append(Component.text(title, NamedTextColor.RED))
            .append(Component.newline())
            .append(Component.text("Reason: ", NamedTextColor.GRAY))
            .append(Component.text(reason == null ? "Network blacklist" : reason, NamedTextColor.WHITE))
            .build();
    }

    private Optional<UUID> uuid(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
