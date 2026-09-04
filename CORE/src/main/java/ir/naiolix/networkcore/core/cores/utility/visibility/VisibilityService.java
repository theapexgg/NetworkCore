package ir.naiolix.networkcore.core.cores.utility.visibility;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.VisibilityUpdatePayload;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankMeta;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankProvider;
import ir.naiolix.networkcore.core.cores.utility.visibility.repository.VisibilityRepository;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class VisibilityService {

    private static final String VANISH_PERMISSION = "networkcore.vanish.see";
    private static final Duration OFFLINE_TTL = Duration.ofMinutes(30);
    private static final long SWEEP_INTERVAL_TICKS = 20L * 60L;

    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final VisibilityRepository repository;
    private final DisguiseRankProvider ranks;
    private final Map<UUID, VisibilityState> states;
    private final Map<UUID, CompletableFuture<Void>> preloadFutures;
    private final MiniMessage miniMessage;
    private NetworkSubscription subscription;
    private BukkitTask sweepTask;

    public VisibilityService(
        NetworkCorePlugin plugin,
        NetworkService network,
        VisibilityRepository repository,
        DisguiseRankProvider ranks
    ) {
        this.plugin = plugin;
        this.network = network;
        this.repository = repository;
        this.ranks = ranks;
        this.states = new ConcurrentHashMap<>();
        this.preloadFutures = new ConcurrentHashMap<>();
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void start() {
        this.repository.ensureIndexes();
        this.ranks.warmUp();
        this.subscription = this.network.subscribe(
            NetworkChannel.PLAYER_STATE,
            this::handleNetworkMessage
        );
        this.sweepTask = Bukkit.getScheduler().runTaskTimer(
            this.plugin,
            this::sweepOfflineStates,
            SWEEP_INTERVAL_TICKS,
            SWEEP_INTERVAL_TICKS
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        BukkitTask sweep = this.sweepTask;
        this.sweepTask = null;
        if (sweep != null) {
            sweep.cancel();
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removeMetadata("networkcore-vanished", this.plugin);
            resetDisguise(player);
        }

        this.preloadFutures.clear();
        this.states.clear();
    }

    public CompletableFuture<Void> preloadForLogin(UUID playerId, String playerName) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        this.preloadFutures.put(playerId, future);

        // Fire-and-forget — never block AsyncPlayerPreLogin up to 2s on Mongo.
        this.repository.load(playerId).whenComplete((persisted, throwable) -> {
            try {
                if (throwable != null || persisted == null || persisted.isEmpty()) {
                    this.states.remove(playerId);
                    return;
                }

                VisibilityState state = persisted.get();
                if (!state.vanished() && !state.disguised()) {
                    this.states.remove(playerId);
                    return;
                }

                put(new VisibilityState(
                    playerId,
                    playerName,
                    this.network.localServer().nodeId(),
                    state.vanished(),
                    state.disguised(),
                    state.disguiseName(),
                    state.rank(),
                    state.prefix(),
                    state.suffix(),
                    Instant.now()
                ));

                // Pre-login finished before Mongo — apply once they are online.
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    Player online = Bukkit.getPlayer(playerId);
                    if (online == null || !online.isOnline()) {
                        return;
                    }

                    applyLoadedState(online);
                    if (isVanished(playerId)) {
                        applyLocal(online);
                    }
                });
            } finally {
                future.complete(null);
                this.preloadFutures.remove(playerId, future);
            }
        });

        return future;
    }

    public CompletableFuture<Void> preloadFuture(UUID playerId) {
        return this.preloadFutures.getOrDefault(playerId, CompletableFuture.completedFuture(null));
    }

    public boolean isVanished(UUID playerId) {
        return state(playerId).map(VisibilityState::vanished).orElse(false);
    }

    public boolean canSee(CommandSenderView viewer, UUID targetId) {
        return !isVanished(targetId) || viewer.hasPermission(VANISH_PERMISSION);
    }

    public boolean canContact(CommandSenderView sender, UUID targetId) {
        return canSee(sender, targetId);
    }

    public Optional<VisibilityState> state(UUID playerId) {
        return Optional.ofNullable(this.states.get(playerId));
    }

    public Collection<VisibilityState> states() {
        return this.states.values();
    }

    public DisguiseRankProvider ranks() {
        return this.ranks;
    }

    public String displayName(UUID playerId, String fallback) {
        return state(playerId)
            .map(VisibilityState::visibleName)
            .filter(name -> !name.isBlank())
            .orElse(fallback);
    }

    public String prefix(UUID playerId, String fallback) {
        return state(playerId)
            .filter(VisibilityState::disguised)
            .map(VisibilityState::prefix)
            .filter(value -> !value.isBlank())
            .orElse(fallback);
    }

    public String suffix(UUID playerId, String fallback) {
        return state(playerId)
            .filter(VisibilityState::disguised)
            .map(VisibilityState::suffix)
            .filter(value -> !value.isBlank())
            .orElse(fallback);
    }

    public boolean toggleVanish(Player player) {
        boolean next = !isVanished(player.getUniqueId());
        setVanish(player, next, false);
        return next;
    }

    public void setVanish(Player player, boolean vanished, boolean silent) {
        VisibilityState previous = this.states.get(player.getUniqueId());
        VisibilityState next = new VisibilityState(
            player.getUniqueId(),
            player.getName(),
            this.network.localServer().nodeId(),
            vanished,
            previous != null && previous.disguised(),
            previous == null ? null : previous.disguiseName(),
            previous == null ? defaultRank(player) : previous.rank(),
            previous == null ? "" : previous.prefix(),
            previous == null ? "" : previous.suffix(),
            Instant.now()
        );
        put(next);
        applyLocal(player);
        persist(next);
        publish(next);

        if (!silent) {
            player.setMetadata(
                "networkcore-vanished",
                new FixedMetadataValue(this.plugin, vanished)
            );
        }
    }

    public void disguise(Player player, String disguiseName) {
        disguise(player, disguiseName, defaultRank(player));
    }

    public void disguise(Player player, String disguiseName, String rankName) {
        String clean = sanitizeName(disguiseName);
        DisguiseRankMeta meta = this.ranks.rank(rankName);
        VisibilityState previous = this.states.get(player.getUniqueId());
        VisibilityState next = new VisibilityState(
            player.getUniqueId(),
            player.getName(),
            this.network.localServer().nodeId(),
            previous != null && previous.vanished(),
            true,
            clean,
            meta.name(),
            meta.prefix(),
            meta.suffix(),
            Instant.now()
        );
        put(next);
        applyDisguise(player, next);
        persist(next);
        publish(next);
        remindDisguise(player, next);
    }

    public void disguiseRank(Player player, String rankName) {
        String name = state(player.getUniqueId())
            .map(VisibilityState::visibleName)
            .orElse(player.getName());
        disguise(player, name, rankName);
    }

    public void undisguise(Player player) {
        VisibilityState previous = this.states.get(player.getUniqueId());
        VisibilityState next = new VisibilityState(
            player.getUniqueId(),
            player.getName(),
            this.network.localServer().nodeId(),
            previous != null && previous.vanished(),
            false,
            null,
            defaultRank(player),
            "",
            "",
            Instant.now()
        );
        put(next);
        resetDisguise(player);
        persist(next);
        publish(next);
    }

    public void applyForJoin(Player joiner) {
        applyLoadedState(joiner);

        // Only hide vanished targets. Everyone else is already visible — calling
        // show() for the whole online list is a join packet storm.
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(joiner)) {
                continue;
            }

            if (isVanished(target.getUniqueId()) && !joiner.hasPermission(VANISH_PERMISSION)) {
                PlayerCompat.hide(joiner, target);
            }
        }

        if (isVanished(joiner.getUniqueId())) {
            applyLocal(joiner);
        }
    }

    private void applyLoadedState(Player joiner) {
        VisibilityState state = this.states.get(joiner.getUniqueId());
        if (state == null) {
            return;
        }

        String localNode = this.network.localServer().nodeId();
        boolean identityChanged = !localNode.equals(state.serverId())
            || !joiner.getName().equals(state.playerName());

        VisibilityState next = new VisibilityState(
            joiner.getUniqueId(),
            joiner.getName(),
            localNode,
            state.vanished(),
            state.disguised(),
            state.disguiseName(),
            state.rank(),
            state.prefix(),
            state.suffix(),
            Instant.now()
        );
        put(next);

        if (identityChanged) {
            persist(next);
            publish(next);
        }

        if (next.disguised()) {
            applyDisguise(joiner, next);
            remindDisguise(joiner, next);
        } else {
            resetDisguise(joiner);
        }
    }

    public void removeLocal(Player player) {
        player.removeMetadata("networkcore-vanished", this.plugin);
        VisibilityState state = this.states.get(player.getUniqueId());
        if (state == null) {
            return;
        }

        if (!state.vanished() && !state.disguised()) {
            this.states.remove(player.getUniqueId());
        }
    }

    private void put(VisibilityState state) {
        this.states.put(state.playerId(), state);
    }

    private void applyLocal(Player target) {
        boolean vanished = isVanished(target.getUniqueId());
        target.setMetadata("networkcore-vanished", new FixedMetadataValue(this.plugin, vanished));

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(target)) {
                continue;
            }

            if (vanished) {
                if (!viewer.hasPermission(VANISH_PERMISSION)) {
                    PlayerCompat.hide(viewer, target);
                }
            } else {
                PlayerCompat.show(viewer, target);
            }
        }
    }

    private void applyDisguise(Player player, VisibilityState state) {
        String component = LegacyText.miniMessage(displayComponent(state));
        PlayerCompat.displayName(player, component);
        PlayerCompat.listName(player, component);
        player.setCustomName(state.visibleName());
        player.setCustomNameVisible(false);
    }

    private void resetDisguise(Player player) {
        PlayerCompat.displayName(player, player.getName());
        PlayerCompat.listName(player, player.getName());
        player.setCustomName(null);
        player.setCustomNameVisible(false);
    }

    private void remindDisguise(Player player, VisibilityState state) {
        player.sendMessage(LegacyText.miniMessage(
            "<dark_gray>▸</dark_gray> <gray>You are disguised as <yellow>"
                + safe(state.visibleName()) + "</yellow> <dark_gray>|</dark_gray> <gray>rank "
                + "<yellow>" + safe(state.rank()) + "</yellow><gray>.</gray>"
        ));
    }

    private void persist(VisibilityState state) {
        if (state.vanished() || state.disguised()) {
            this.repository.save(state);
            return;
        }

        this.repository.delete(state.playerId());
    }

    private void publish(VisibilityState state) {
        VisibilityUpdatePayload payload = new VisibilityUpdatePayload(
            PayloadKind.VISIBILITY_UPDATE,
            state.playerId().toString(),
            state.playerName(),
            state.serverId(),
            state.vanished(),
            state.disguised(),
            state.disguiseName(),
            state.rank(),
            state.prefix(),
            state.suffix(),
            state.updatedAt().toEpochMilli()
        );
        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void handleNetworkMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.VISIBILITY_UPDATE) {
            return;
        }

        PayloadCodec.decode(message.payload(), VisibilityUpdatePayload.class)
            .ifPresent(payload -> handleUpdate(message, payload));
    }

    private void handleUpdate(NetworkMessage message, VisibilityUpdatePayload payload) {
        UUID playerId;

        try {
            playerId = UUID.fromString(payload.playerId());
        } catch (IllegalArgumentException exception) {
            return;
        }

        VisibilityState state = new VisibilityState(
            playerId,
            payload.playerName(),
            payload.serverId(),
            payload.vanished(),
            payload.disguised(),
            payload.disguiseName(),
            empty(payload.disguiseRank(), "default"),
            empty(payload.disguisePrefix(), ""),
            empty(payload.disguiseSuffix(), ""),
            Instant.ofEpochMilli(payload.timestamp())
        );
        put(state);

        // Local already applied persist/publish path — skip self-echo applyLocal.
        if (this.network.localServer().nodeId().equals(message.sourceNode())) {
            return;
        }

        Player local = Bukkit.getPlayer(playerId);

        if (local == null) {
            return;
        }

        Bukkit.getScheduler().runTask(this.plugin, () -> {
            applyLocal(local);

            if (state.disguised()) {
                applyDisguise(local, state);
            } else {
                resetDisguise(local);
            }
        });
    }

    private void sweepOfflineStates() {
        Instant cutoff = Instant.now().minus(OFFLINE_TTL);
        Set<UUID> online = networkOnlineIds();

        for (Map.Entry<UUID, VisibilityState> entry : this.states.entrySet()) {
            UUID playerId = entry.getKey();
            VisibilityState state = entry.getValue();
            if (online.contains(playerId)) {
                continue;
            }

            if (state.updatedAt().isBefore(cutoff)) {
                this.states.remove(playerId, state);
            }
        }
    }

    private Set<UUID> networkOnlineIds() {
        Set<UUID> online = new HashSet<>();
        try {
            for (NetworkPlayerSnapshot snapshot : PlayerCore.getInstance().players().onlinePlayers()) {
                online.add(snapshot.uniqueId());
            }
        } catch (IllegalStateException ignored) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                online.add(player.getUniqueId());
            }
        }
        return online;
    }

    public boolean isNetworkOnline(UUID playerId) {
        if (playerId == null) {
            return false;
        }

        Player local = Bukkit.getPlayer(playerId);
        if (local != null && local.isOnline()) {
            return true;
        }

        try {
            return PlayerCore.getInstance().players().findOnline(playerId)
                .toCompletableFuture()
                .getNow(Optional.empty())
                .isPresent();
        } catch (IllegalStateException ignored) {
            return false;
        }
    }

    private String defaultRank(Player player) {
        return this.ranks.bestGroup(player.getUniqueId());
    }

    private String displayComponent(VisibilityState state) {
        return colorMeta(state.prefix()) + safe(state.visibleName()) + colorMeta(state.suffix());
    }

    private String sanitizeName(String input) {
        String value = input == null ? "" : input.trim();
        value = value.replaceAll("[^A-Za-z0-9_]{1,}", "");

        if (value.length() > 16) {
            return value.substring(0, 16);
        }

        return value;
    }

    private String empty(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String colorMeta(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String result = value.replace('§', '&');
        return result
            .replace("&0", "<black>").replace("&1", "<dark_blue>")
            .replace("&2", "<dark_green>").replace("&3", "<dark_aqua>")
            .replace("&4", "<dark_red>").replace("&5", "<dark_purple>")
            .replace("&6", "<gold>").replace("&7", "<gray>")
            .replace("&8", "<dark_gray>").replace("&9", "<blue>")
            .replace("&a", "<green>").replace("&b", "<aqua>")
            .replace("&c", "<red>").replace("&d", "<light_purple>")
            .replace("&e", "<yellow>").replace("&f", "<white>")
            .replace("&l", "<bold>").replace("&r", "<reset>");
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
