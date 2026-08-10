package ir.naiolix.networkcore.core.cores.travel.listener;

import ir.naiolix.networkcore.core.cores.travel.service.TeleportService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TravelListener implements Listener {

    private final TeleportService teleports;

    public TravelListener(TeleportService teleports) {
        this.teleports = teleports;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        this.teleports.handleMove(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.teleports.cancel(event.getPlayer().getUniqueId());
    }
}
