package ir.naiolix.networkcore.core.cores.utility.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AfkService {

    private final Set<UUID> afkPlayers;

    public AfkService() {
        this.afkPlayers = ConcurrentHashMap.newKeySet();
    }

    public boolean toggle(UUID playerId) {
        if (this.afkPlayers.remove(playerId)) {
            return false;
        }

        this.afkPlayers.add(playerId);
        return true;
    }

    public void clear(UUID playerId) {
        this.afkPlayers.remove(playerId);
    }

    public void clearAll() {
        this.afkPlayers.clear();
    }
}
