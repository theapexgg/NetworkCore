package ir.naiolix.networkcore.core.cores.utility.service;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BackService {

    private final Map<UUID, Location> locations;

    public BackService() {
        this.locations = new ConcurrentHashMap<>();
    }

    public void save(Player player, Location location) {
        if (player == null || location == null) {
            return;
        }

        this.locations.put(player.getUniqueId(), location.clone());
    }

    public Optional<Location> previous(Player player) {
        Location location = this.locations.get(player.getUniqueId());

        if (location == null) {
            return Optional.empty();
        }

        return Optional.of(location.clone());
    }

    public void clear(UUID playerId) {
        this.locations.remove(playerId);
    }

    public void clearAll() {
        this.locations.clear();
    }
}
