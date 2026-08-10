package ir.naiolix.networkcore.core.cores.utility.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NickService {

    private final Map<UUID, Component> originalDisplayNames;
    private final Map<UUID, Component> originalListNames;
    private final MiniMessage miniMessage;

    public NickService() {
        this.originalDisplayNames = new ConcurrentHashMap<>();
        this.originalListNames = new ConcurrentHashMap<>();
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void nick(Player player, String nick) {
        UUID playerId = player.getUniqueId();
        this.originalDisplayNames.putIfAbsent(playerId, player.displayName());
        this.originalListNames.putIfAbsent(playerId, player.playerListName());

        Component displayName = this.miniMessage.deserialize(nick);
        player.displayName(displayName);
        player.playerListName(displayName);
    }

    public void reset(Player player) {
        UUID playerId = player.getUniqueId();
        Component displayName = this.originalDisplayNames.remove(playerId);
        Component listName = this.originalListNames.remove(playerId);

        if (displayName == null) {
            player.displayName(Component.text(player.getName()));
        } else {
            player.displayName(displayName);
        }

        if (listName == null) {
            player.playerListName(Component.text(player.getName()));
        } else {
            player.playerListName(listName);
        }
    }

    public void clearAll() {
        this.originalDisplayNames.clear();
        this.originalListNames.clear();
    }
}
