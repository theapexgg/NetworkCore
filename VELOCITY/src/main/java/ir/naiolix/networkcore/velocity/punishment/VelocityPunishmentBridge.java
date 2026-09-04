package ir.naiolix.networkcore.velocity.punishment;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PunishmentUpdatePayload;
import ir.naiolix.networkcore.common.punishment.BlacklistRedisStore;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.net.InetAddress;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VelocityPunishmentBridge {

    private final ProxyServer proxy;
    private final DefaultNetworkService networkService;
    private final VelocityLogger logger;
    private final BlacklistRedisStore blacklistStore;
    private final Map<UUID, Long> blacklistedPlayers;
    private final Map<String, Long> blacklistedIps;
    private final Map<UUID, Long> bannedPlayers;
    private final MiniMessage miniMessage;
    private NetworkSubscription subscription;

    public VelocityPunishmentBridge(
        ProxyServer proxy,
        DefaultNetworkService networkService,
        VelocityLogger logger,
        BlacklistRedisStore blacklistStore
    ) {
        this.proxy = proxy;
        this.networkService = networkService;
        this.logger = logger;
        this.blacklistStore = blacklistStore;
        this.blacklistedPlayers = new ConcurrentHashMap<>();
        this.blacklistedIps = new ConcurrentHashMap<>();
        this.bannedPlayers = new ConcurrentHashMap<>();
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.PUNISHMENT,
            this::handlePunishmentMessage
        );
        hydrateFromRedis();
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.blacklistedPlayers.clear();
        this.blacklistedIps.clear();
        this.bannedPlayers.clear();
    }

    @Subscribe
    public void onPreLogin(PreLoginEvent event) {
        if (event.getResult().isAllowed() && ipBlocked(event.getConnection().getRemoteAddress().getAddress())) {
            event.setResult(PreLoginEvent.PreLoginComponentResult.denied(blacklistComponent(null)));
        }
    }

    @Subscribe
    public void onLogin(LoginEvent event) {
        Player player = event.getPlayer();
        Long banExpiry = activeExpiry(this.bannedPlayers, player.getUniqueId());
        if (banExpiry != null) {
            event.setResult(ResultedEvent.ComponentResult.denied(banComponent(null, banExpiry)));
            return;
        }

        if (activeExpiry(this.blacklistedPlayers, player.getUniqueId()) != null
            || ipBlocked(player.getRemoteAddress() == null
                ? null
                : player.getRemoteAddress().getAddress())) {
            event.setResult(ResultedEvent.ComponentResult.denied(blacklistComponent(null)));
        }
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        Player player = event.getPlayer();
        Long banExpiry = activeExpiry(this.bannedPlayers, player.getUniqueId());
        if (banExpiry != null) {
            disconnect(player, banComponent(null, banExpiry));
            return;
        }

        if (activeExpiry(this.blacklistedPlayers, player.getUniqueId()) != null
            || ipBlocked(player.getRemoteAddress() == null
                ? null
                : player.getRemoteAddress().getAddress())) {
            disconnect(player, blacklistComponent(null));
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
        String type = payload.type() == null ? "" : payload.type();
        boolean ban = "BAN".equalsIgnoreCase(type);
        boolean blacklist = "BLACKLIST".equalsIgnoreCase(type);
        if (!ban && !blacklist) {
            return;
        }

        Optional<UUID> targetId = uuid(payload.targetId());
        if (targetId.isEmpty()) {
            targetId = uuidFromTargetKey(payload.targetKey());
        }

        long expiry = expiryMillis(payload.expiresAt());

        if ("revoked".equalsIgnoreCase(payload.action())) {
            if (ban) {
                targetId.ifPresent(this.bannedPlayers::remove);
            } else {
                targetId.ifPresent(this.blacklistedPlayers::remove);
                removeIp(payload.targetKey());
            }
            return;
        }

        if (!"created".equalsIgnoreCase(payload.action()) || !payload.active()) {
            return;
        }

        if (ban) {
            targetId.ifPresent(id -> this.bannedPlayers.put(id, expiry));
            targetId.flatMap(this.proxy::getPlayer)
                .ifPresent(player -> disconnect(player, banComponent(payload.reason(), expiry)));
            return;
        }

        targetId.ifPresent(id -> this.blacklistedPlayers.put(id, expiry));
        addIp(payload.targetKey(), expiry);
        targetId.flatMap(this.proxy::getPlayer)
            .ifPresent(player -> disconnect(player, blacklistComponent(payload.reason())));
    }

    private void hydrateFromRedis() {
        if (this.blacklistStore == null) {
            return;
        }

        try {
            this.blacklistedPlayers.putAll(this.blacklistStore.loadPlayers());
            this.blacklistedIps.putAll(this.blacklistStore.loadIps());
            this.bannedPlayers.putAll(this.blacklistStore.loadBanPlayers());
            this.logger.info(
                "Loaded {} bans, {} blacklisted players, and {} IPs from Redis.",
                this.bannedPlayers.size(),
                this.blacklistedPlayers.size(),
                this.blacklistedIps.size()
            );
        } catch (RuntimeException exception) {
            this.logger.warning("Could not load the Redis punishment index.");
        }
    }

    private boolean ipBlocked(InetAddress address) {
        if (address == null || this.blacklistedIps.isEmpty()) {
            return false;
        }

        String hash = BlacklistRedisStore.hashIp(address.getHostAddress());
        Long expiry = this.blacklistedIps.get(hash);
        if (expiry == null) {
            return false;
        }
        if (expiry != -1L && expiry <= System.currentTimeMillis()) {
            // Memory only — Lettuce sync() on the login thread stalls the proxy.
            this.blacklistedIps.remove(hash, expiry);
            return false;
        }
        return true;
    }

    private Long activeExpiry(Map<UUID, Long> map, UUID playerId) {
        Long expiry = map.get(playerId);
        if (expiry == null) {
            return null;
        }
        if (expiry != -1L && expiry <= System.currentTimeMillis()) {
            // Memory only — Lettuce sync() on the login thread stalls the proxy.
            map.remove(playerId, expiry);
            return null;
        }
        return expiry;
    }

    private void addIp(String targetKey, long expiry) {
        ipHash(targetKey).ifPresent(hash -> this.blacklistedIps.put(hash, expiry));
    }

    private void removeIp(String targetKey) {
        ipHash(targetKey).ifPresent(this.blacklistedIps::remove);
    }

    private Optional<String> ipHash(String targetKey) {
        if (targetKey == null || !targetKey.regionMatches(true, 0, "ip:", 0, 3)) {
            return Optional.empty();
        }

        String hash = targetKey.substring(3);
        return hash.isBlank() ? Optional.empty() : Optional.of(hash.toLowerCase());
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

    private Component banComponent(String reason, long expiry) {
        String expiryText = expiry == -1L ? "Never" : java.time.Instant.ofEpochMilli(expiry).toString();
        String safeReason = reason == null || reason.isBlank() ? "Network ban" : reason;
        return this.miniMessage.deserialize(
            "<red>You are banned from this network.</red>\n"
                + "<gray>Reason:</gray> <white>" + escape(safeReason) + "</white>\n"
                + "<gray>Expires:</gray> <white>" + escape(expiryText) + "</white>"
        );
    }

    private Component blacklistComponent(String reason) {
        String safeReason = reason == null || reason.isBlank() ? "Network blacklist" : reason;
        return this.miniMessage.deserialize(
            "<red>You are blacklisted from this network.</red>\n"
                + "<gray>Reason:</gray> <white>" + escape(safeReason) + "</white>"
        );
    }

    private void disconnect(Player player, Component component) {
        this.logger.info("Disconnecting {} from proxy after network punishment.", player.getUsername());
        player.disconnect(component);
    }

    private String escape(String value) {
        return value.replace("<", "\\<");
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

    private Optional<UUID> uuidFromTargetKey(String targetKey) {
        if (targetKey == null || targetKey.isBlank()) {
            return Optional.empty();
        }

        String prefix = "player:";
        if (!targetKey.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return Optional.empty();
        }

        return uuid(targetKey.substring(prefix.length()));
    }
}
