package ir.naiolix.networkcore.core.cores.utility.service;

import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class JoinNotifyService {

    private final Set<UUID> muted;

    public JoinNotifyService() {
        this.muted = ConcurrentHashMap.newKeySet();
    }

    public boolean toggle(UUID playerId) {
        if (this.muted.remove(playerId)) {
            return true;
        }

        this.muted.add(playerId);
        return false;
    }

    public boolean enabled(UUID playerId) {
        return !this.muted.contains(playerId);
    }

    public boolean canReceive(Player player, String permission) {
        return player != null
            && permission != null
            && !permission.isBlank()
            && player.hasPermission(permission)
            && enabled(player.getUniqueId());
    }

    public void clear(UUID playerId) {
        this.muted.remove(playerId);
    }

    public void clearAll() {
        this.muted.clear();
    }
}
