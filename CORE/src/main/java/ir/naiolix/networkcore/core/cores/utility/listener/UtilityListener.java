package ir.naiolix.networkcore.core.cores.utility.listener;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.service.AfkService;
import ir.naiolix.networkcore.core.cores.utility.service.BackService;
import ir.naiolix.networkcore.core.cores.utility.service.GodModeService;
import ir.naiolix.networkcore.core.cores.utility.service.JoinNotifyService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.function.Supplier;

public final class UtilityListener implements Listener {

    private final Supplier<UtilitySettings> settings;
    private final GodModeService godMode;
    private final BackService back;
    private final AfkService afk;
    private final JoinNotifyService joinNotify;

    public UtilityListener(
        Supplier<UtilitySettings> settings,
        GodModeService godMode,
        BackService back,
        AfkService afk,
        JoinNotifyService joinNotify
    ) {
        this.settings = settings;
        this.godMode = godMode;
        this.back = back;
        this.afk = afk;
        this.joinNotify = joinNotify;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!this.godMode.enabled(event.getEntity().getUniqueId())) {
            return;
        }

        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!this.settings.get().policy().backCaptureTeleports()) {
            return;
        }

        this.back.save(event.getPlayer(), event.getFrom());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (!this.settings.get().policy().backCaptureDeaths()) {
            return;
        }

        this.back.save(event.getEntity(), event.getEntity().getLocation());
    }


    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.godMode.clear(event.getPlayer().getUniqueId());
        this.afk.clear(event.getPlayer().getUniqueId());
        this.joinNotify.clear(event.getPlayer().getUniqueId());
    }
}
