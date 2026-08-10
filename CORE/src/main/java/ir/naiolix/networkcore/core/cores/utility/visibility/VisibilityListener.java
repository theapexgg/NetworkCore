package ir.naiolix.networkcore.core.cores.utility.visibility;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class VisibilityListener implements Listener {

    private final VisibilityService service;

    public VisibilityListener(VisibilityService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        this.service.preloadForLogin(event.getUniqueId(), event.getName());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.service.applyForJoin(player);

        if (this.service.isVanished(player.getUniqueId())) {
            event.setJoinMessage(null);
            return;
        }

        String name = VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        event.setJoinMessage("§8[§a+§8] §e" + name + " §7joined the network.");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (this.service.isVanished(player.getUniqueId())) {
            event.setQuitMessage(null);
        } else {
            String name = VisibilityNames.visibleName(player.getUniqueId(), player.getName());
            event.setQuitMessage("§8[§c-§8] §e" + name + " §7left the network.");
        }

        this.service.removeLocal(player);
    }
}
