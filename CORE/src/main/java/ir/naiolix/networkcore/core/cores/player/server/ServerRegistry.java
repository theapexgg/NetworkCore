package ir.naiolix.networkcore.core.cores.player.server;

import ir.naiolix.networkcore.api.server.NetworkServerService;
import ir.naiolix.networkcore.api.server.NetworkServerSnapshot;
import ir.naiolix.networkcore.api.server.NetworkServerStatus;
import ir.naiolix.networkcore.api.server.ServerRole;
import ir.naiolix.networkcore.configuration.settings.player.PlayerNetworkSettings;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ServerRegistry implements NetworkServerService {

    private final Map<String, NetworkServerSnapshot> servers;
    private final Set<String> velocityServers;
    private volatile Duration staleAfter;
    private volatile Map<String, String> displayNames;

    public ServerRegistry(PlayerNetworkSettings settings) {
        this.servers = new ConcurrentHashMap<>();
        this.velocityServers = ConcurrentHashMap.newKeySet();
        this.staleAfter = settings.staleServerAfter();
        this.displayNames = settings.serverDisplayNames();
        preload(settings);
    }

    public void reconfigure(PlayerNetworkSettings settings) {
        this.staleAfter = settings.staleServerAfter();
        this.displayNames = settings.serverDisplayNames();

        for (String serverId : settings.knownServers()) {
            this.servers.computeIfAbsent(serverId, this::unknownSnapshot);
        }
    }

    public void heartbeat(
        String serverId,
        String displayName,
        ServerRole role,
        boolean publiclyVisible,
        int players,
        double tps,
        Instant when,
        String origin
    ) {
        String normalized = normalize(serverId);

        if (isVelocity(origin)) {
            this.velocityServers.add(normalized);
            authoritativeHeartbeat(
                serverId,
                displayName,
                role,
                publiclyVisible,
                players,
                tps,
                when
            );
            removeNonVelocityDuplicate(normalized);
            return;
        }

        if (!this.velocityServers.isEmpty() && !this.velocityServers.contains(normalized)) {
            return;
        }

        metricsHeartbeat(serverId, displayName, role, publiclyVisible, players, tps, when);
    }

    @Override
    public Optional<NetworkServerSnapshot> findServer(String serverId) {
        return resolveServer(serverId).map(this::withFreshStatus);
    }

    @Override
    public Collection<NetworkServerSnapshot> servers() {
        return this.servers.values()
            .stream()
            .filter(this::visibleInVelocityRegistry)
            .map(this::withFreshStatus)
            .sorted(Comparator.comparing(NetworkServerSnapshot::displayName))
            .toList();
    }

    public Optional<String> resolveInput(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }

        String normalized = normalize(input);

        return servers().stream()
            .filter(server -> normalize(server.serverId()).equals(normalized)
                || normalize(server.displayName()).equals(normalized))
            .map(NetworkServerSnapshot::serverId)
            .findFirst();
    }

    public String displayName(String serverId) {
        return resolveServer(serverId)
            .map(NetworkServerSnapshot::displayName)
            .orElseGet(() -> displayName(serverId, serverId));
    }

    public boolean known(String serverId) {
        return resolveInput(serverId).isPresent();
    }

    public void clear() {
        this.servers.clear();
        this.velocityServers.clear();
    }

    private void authoritativeHeartbeat(
        String serverId,
        String displayName,
        ServerRole role,
        boolean publiclyVisible,
        int players,
        double tps,
        Instant when
    ) {
        String cleanDisplay = displayName(serverId, displayName);
        NetworkServerSnapshot previous = this.servers.get(serverId);
        double resolvedTps = tps <= 0.0D && previous != null ? previous.tps() : tps;
        this.servers.put(serverId, new NetworkServerSnapshot(
            serverId,
            cleanDisplay,
            role,
            publiclyVisible,
            players,
            resolvedTps,
            NetworkServerStatus.ONLINE,
            when
        ));
    }

    private void metricsHeartbeat(
        String serverId,
        String displayName,
        ServerRole role,
        boolean publiclyVisible,
        int players,
        double tps,
        Instant when
    ) {
        NetworkServerSnapshot previous = this.servers.get(serverId);

        if (previous == null) {
            authoritativeHeartbeat(
                serverId,
                displayName,
                role,
                publiclyVisible,
                players,
                tps,
                when
            );
            return;
        }

        double resolvedTps = tps <= 0.0D ? previous.tps() : tps;
        this.servers.put(serverId, new NetworkServerSnapshot(
            previous.serverId(),
            previous.displayName(),
            previous.role(),
            previous.publiclyVisible(),
            previous.onlinePlayers(),
            resolvedTps,
            NetworkServerStatus.ONLINE,
            when
        ));
    }

    private void removeNonVelocityDuplicate(String normalizedVelocityId) {
        this.servers.keySet().removeIf(serverId -> {
            String normalized = normalize(serverId);
            return !this.velocityServers.contains(normalized)
                && likelyLegacyDuplicate(normalized, normalizedVelocityId);
        });
    }

    private boolean visibleInVelocityRegistry(NetworkServerSnapshot snapshot) {
        if (this.velocityServers.isEmpty()) {
            return true;
        }

        return this.velocityServers.contains(normalize(snapshot.serverId()));
    }

    private boolean likelyLegacyDuplicate(String candidate, String velocityId) {
        if (candidate.equals(velocityId)) {
            return false;
        }

        return candidate.contains(velocityId)
            || velocityId.contains(candidate)
            || candidate.startsWith("hub-")
            || candidate.startsWith("lobby-")
            || candidate.startsWith("kitpvp-");
    }

    private Optional<NetworkServerSnapshot> resolveServer(String input) {
        Optional<String> resolved = resolveInput(input);

        if (resolved.isEmpty()) {
            return Optional.empty();
        }

        return Optional.ofNullable(this.servers.get(resolved.get()));
    }

    private void preload(PlayerNetworkSettings settings) {
        for (String serverId : settings.knownServers()) {
            this.servers.put(serverId, unknownSnapshot(serverId));
        }
    }

    private NetworkServerSnapshot unknownSnapshot(String serverId) {
        return new NetworkServerSnapshot(
            serverId,
            displayName(serverId, serverId),
            ServerRole.BACKEND,
            true,
            0,
            0.0D,
            NetworkServerStatus.OFFLINE,
            null
        );
    }

    private String displayName(String serverId, String fallback) {
        String configured = configuredDisplayName(serverId);

        if (configured != null && !configured.isBlank()) {
            return configured;
        }

        if (fallback != null && !fallback.isBlank()) {
            return fallback;
        }

        return serverId;
    }

    private String configuredDisplayName(String serverId) {
        String direct = this.displayNames.get(serverId);

        if (direct != null) {
            return direct;
        }

        String normalized = normalize(serverId);

        return this.displayNames.entrySet()
            .stream()
            .filter(entry -> normalize(entry.getKey()).equals(normalized))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(null);
    }

    private NetworkServerSnapshot withFreshStatus(NetworkServerSnapshot snapshot) {
        Instant heartbeat = snapshot.lastHeartbeat();

        if (heartbeat == null) {
            return snapshot;
        }

        if (heartbeat.plus(this.staleAfter).isBefore(Instant.now())) {
            return new NetworkServerSnapshot(
                snapshot.serverId(),
                snapshot.displayName(),
                snapshot.role(),
                snapshot.publiclyVisible(),
                snapshot.onlinePlayers(),
                snapshot.tps(),
                NetworkServerStatus.STALE,
                heartbeat
            );
        }

        return snapshot;
    }

    private boolean isVelocity(String origin) {
        return origin != null && origin.equalsIgnoreCase("VELOCITY");
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace("_", "-").trim();
    }
}
