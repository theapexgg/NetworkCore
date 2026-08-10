package ir.naiolix.networkcore.core.cores.mod.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FreezeService {

    private final Set<UUID> frozenPlayers;

    public FreezeService() {
        this.frozenPlayers = ConcurrentHashMap.newKeySet();
    }

    public boolean freeze(UUID playerId) {
        return this.frozenPlayers.add(playerId);
    }

    public boolean unfreeze(UUID playerId) {
        return this.frozenPlayers.remove(playerId);
    }

    public boolean toggle(UUID playerId) {
        if (this.frozenPlayers.remove(playerId)) {
            return false;
        }

        this.frozenPlayers.add(playerId);
        return true;
    }

    public boolean frozen(UUID playerId) {
        return this.frozenPlayers.contains(playerId);
    }

    public void clear() {
        this.frozenPlayers.clear();
    }
}
