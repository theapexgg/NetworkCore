package ir.naiolix.networkcore.core.cores.player.listener;

import ir.naiolix.networkcore.core.cores.player.service.PlayerPresenceService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerConnectionListener implements Listener {

    private final PlayerPresenceService presenceService;

    public PlayerConnectionListener(PlayerPresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.presenceService.publishLocalJoin(event.getPlayer());
        this.presenceService.prune();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.presenceService.prune();
    }
}
