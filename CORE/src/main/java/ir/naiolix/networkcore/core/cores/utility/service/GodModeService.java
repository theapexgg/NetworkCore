package ir.naiolix.networkcore.core.cores.utility.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GodModeService {

    private final Set<UUID> enabled;

    public GodModeService() {
        this.enabled = ConcurrentHashMap.newKeySet();
    }

    public boolean toggle(UUID playerId) {
        if (this.enabled.remove(playerId)) {
            return false;
        }

        this.enabled.add(playerId);
        return true;
    }

    public boolean set(UUID playerId, boolean state) {
        if (state) {
            this.enabled.add(playerId);
            return true;
        }

        this.enabled.remove(playerId);
        return false;
    }

    public boolean enabled(UUID playerId) {
        return this.enabled.contains(playerId);
    }

    public void clear(UUID playerId) {
        this.enabled.remove(playerId);
    }

    public void clearAll() {
        this.enabled.clear();
    }
}
