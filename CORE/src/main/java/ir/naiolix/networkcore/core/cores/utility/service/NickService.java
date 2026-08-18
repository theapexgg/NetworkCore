package ir.naiolix.networkcore.core.cores.utility.service;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.compat.PlayerCompat;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NickService {

    private final Map<UUID, String> originalDisplayNames;
    private final Map<UUID, String> originalListNames;

    public NickService() {
        this.originalDisplayNames = new ConcurrentHashMap<>();
        this.originalListNames = new ConcurrentHashMap<>();
    }

    public void nick(Player player, String nick) {
        UUID playerId = player.getUniqueId();
        this.originalDisplayNames.putIfAbsent(playerId, PlayerCompat.displayName(player));
        this.originalListNames.putIfAbsent(playerId, PlayerCompat.listName(player));

        String displayName = LegacyText.miniMessage(nick);
        PlayerCompat.displayName(player, displayName);
        PlayerCompat.listName(player, displayName);
    }

    public void reset(Player player) {
        UUID playerId = player.getUniqueId();
        String displayName = this.originalDisplayNames.remove(playerId);
        String listName = this.originalListNames.remove(playerId);

        PlayerCompat.displayName(player, displayName == null ? player.getName() : displayName);
        PlayerCompat.listName(player, listName == null ? player.getName() : listName);
    }

    public void clearAll() {
        this.originalDisplayNames.clear();
        this.originalListNames.clear();
    }
}
