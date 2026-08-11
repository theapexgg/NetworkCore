package ir.naiolix.networkcore.core.cores.utility.visibility;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.VisibilityUpdatePayload;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.player.service.PlayerPresenceService;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankMeta;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankProvider;
import ir.naiolix.networkcore.core.cores.utility.visibility.repository.VisibilityRepository;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class VisibilityService {

    private static final String VANISH_PERMISSION = "networkcore.vanish.see";
    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final VisibilityRepository repository;
    private final DisguiseRankProvider ranks;
    private final Map<UUID, VisibilityState> states;
    private final MiniMessage miniMessage;
    private NetworkSubscription subscription;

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
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void start() {
        this.repository.ensureIndexes();
        this.ranks.warmUp();
        this.subscription = this.network.subscribe(
            NetworkChannel.PLAYER_STATE,
            this::handleNetworkMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removeMetadata("networkcore-vanished", this.plugin);
            resetDisguise(player);
        }

        this.states.clear();
    }

    public void preloadForLogin(UUID playerId, String playerName) {
        try {
            Optional<VisibilityState> persisted = this.repository.load(playerId)
                .get(2L, TimeUnit.SECONDS);

            if (persisted.isEmpty()) {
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
        } catch (Exception ignored) {
            this.states.remove(playerId);
        }
    }

    public boolean isVanished(UUID playerId) {
        return state(playerId).map(VisibilityState::vanished).orElse(false);
    }

    public boolean canSee(CommandSenderView viewer, UUID targetId) {
        return !isVanished(targetId) || viewer.hasPermission(VANISH_PERMISSION);
    }

    public boolean canContact(CommandSenderView sender, UUID targetId) {
        return !isVanished(targetId);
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
        syncPublicPresence(player, vanished);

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
        VisibilityState state = this.states.get(joiner.getUniqueId());

        if (state != null) {
            VisibilityState next = new VisibilityState(
                joiner.getUniqueId(),
                joiner.getName(),
                this.network.localServer().nodeId(),
                state.vanished(),
                state.disguised(),
                state.disguiseName(),
                state.rank(),
                state.prefix(),
                state.suffix(),
                Instant.now()
            );
            put(next);
            persist(next);
            publish(next);

            if (next.disguised()) {
                applyDisguise(joiner, next);
                remindDisguise(joiner, next);
            } else {
                resetDisguise(joiner);
            }
        }

        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(joiner)) {
                continue;
            }

            if (isVanished(target.getUniqueId()) && !joiner.hasPermission(VANISH_PERMISSION)) {
                joiner.hidePlayer(this.plugin, target);
            } else {
                joiner.showPlayer(this.plugin, target);
            }
        }

        if (isVanished(joiner.getUniqueId())) {
            applyLocal(joiner);
            syncPublicPresence(joiner, true);
        }
    }

    public void removeLocal(Player player) {
        player.removeMetadata("networkcore-vanished", this.plugin);
    }

    private void syncPublicPresence(Player player, boolean vanished) {
        PlayerPresenceService presence = presenceService();

        if (presence == null) {
            return;
        }

        Instant when = Instant.now();
        String serverId = this.network.localServer().nodeId();

        if (vanished) {
            presence.hideFromPublicPresence(
                player.getUniqueId(),
                player.getName(),
                serverId,
                when
            );
            return;
        }

        presence.showPublicPresence(
            player.getUniqueId(),
            player.getName(),
            serverId,
            when
        );
    }

    private PlayerPresenceService presenceService() {
        try {
            return PlayerCore.getInstance().presence();
        } catch (RuntimeException ignored) {
            return null;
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

            if (vanished && !viewer.hasPermission(VANISH_PERMISSION)) {
                viewer.hidePlayer(this.plugin, target);
            } else {
                viewer.showPlayer(this.plugin, target);
            }
        }
    }

    private void applyDisguise(Player player, VisibilityState state) {
        Component component = this.miniMessage.deserialize(displayComponent(state));
        player.displayName(component);
        player.playerListName(component);
        player.setCustomName(state.visibleName());
        player.setCustomNameVisible(false);
    }

    private void resetDisguise(Player player) {
        Component component = Component.text(player.getName());
        player.displayName(component);
        player.playerListName(component);
        player.setCustomName(null);
        player.setCustomNameVisible(false);
    }

    private void remindDisguise(Player player, VisibilityState state) {
        player.sendMessage(this.miniMessage.deserialize(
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
            .ifPresent(this::handleUpdate);
    }

    private void handleUpdate(VisibilityUpdatePayload payload) {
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
        if (state.vanished()) {
            PlayerPresenceService presence = presenceService();
            if (presence != null) {
                presence.ensurePubliclyOffline(
                    playerId,
                    payload.playerName(),
                    Instant.ofEpochMilli(payload.timestamp())
                );
            }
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
