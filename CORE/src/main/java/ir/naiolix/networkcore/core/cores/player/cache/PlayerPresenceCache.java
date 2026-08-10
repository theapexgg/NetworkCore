package ir.naiolix.networkcore.core.cores.player.cache;

import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.player.NetworkPlayerStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerPresenceCache {

    private final Map<UUID, NetworkPlayerSnapshot> byId;
    private final Map<String, UUID> byName;

    public PlayerPresenceCache() {
        this.byId = new ConcurrentHashMap<>();
        this.byName = new ConcurrentHashMap<>();
    }

    public void online(UUID uniqueId, String name, String serverId, Instant when) {
        update(uniqueId, name, serverId, NetworkPlayerStatus.ONLINE, when);
    }

    public void transferring(UUID uniqueId, String name, String serverId, Instant when) {
        update(uniqueId, name, serverId, NetworkPlayerStatus.TRANSFERRING, when);
    }

    public void offline(UUID uniqueId, String name, String serverId, Instant when) {
        update(uniqueId, name, serverId, NetworkPlayerStatus.OFFLINE, when);
    }

    public Optional<NetworkPlayerSnapshot> find(UUID uniqueId) {
        return Optional.ofNullable(this.byId.get(uniqueId))
            .filter(snapshot -> snapshot.status() == NetworkPlayerStatus.ONLINE
                || snapshot.status() == NetworkPlayerStatus.TRANSFERRING);
    }

    public Optional<NetworkPlayerSnapshot> find(String name) {
        UUID uniqueId = this.byName.get(name.toLowerCase(Locale.ROOT));

        if (uniqueId == null) {
            return Optional.empty();
        }

        return find(uniqueId);
    }

    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return this.byId.values()
            .stream()
            .filter(snapshot -> snapshot.status() == NetworkPlayerStatus.ONLINE
                || snapshot.status() == NetworkPlayerStatus.TRANSFERRING)
            .toList();
    }

    public void prune(Duration ttl) {
        Instant cutoff = Instant.now().minus(ttl);
        this.byId.entrySet().removeIf(entry -> {
            NetworkPlayerSnapshot snapshot = entry.getValue();

            if (snapshot.updatedAt().isAfter(cutoff)) {
                return false;
            }

            this.byName.remove(snapshot.name().toLowerCase(Locale.ROOT), snapshot.uniqueId());
            return true;
        });
    }

    public void clear() {
        this.byId.clear();
        this.byName.clear();
    }

    private void update(
        UUID uniqueId,
        String name,
        String serverId,
        NetworkPlayerStatus status,
        Instant when
    ) {
        NetworkPlayerSnapshot snapshot = new NetworkPlayerSnapshot(
            uniqueId,
            name,
            serverId,
            status,
            when
        );
        this.byId.put(uniqueId, snapshot);
        this.byName.put(name.toLowerCase(Locale.ROOT), uniqueId);
    }
}
