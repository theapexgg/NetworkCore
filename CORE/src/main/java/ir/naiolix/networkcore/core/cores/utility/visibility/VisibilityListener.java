package ir.naiolix.networkcore.core.cores.utility.visibility;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.service.JoinNotifyService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.function.Supplier;

public final class VisibilityListener implements Listener {

    private final VisibilityService service;
    private final JoinNotifyService joinNotify;
    private final Supplier<UtilitySettings> settings;

    public VisibilityListener(
        VisibilityService service,
        JoinNotifyService joinNotify,
        Supplier<UtilitySettings> settings
    ) {
        this.service = service;
        this.joinNotify = joinNotify;
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        this.service.preloadForLogin(event.getUniqueId(), event.getName());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.service.applyForJoin(player);
        event.setJoinMessage(null);

        if (this.service.isVanished(player.getUniqueId())) {
            return;
        }

        String name = VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        notifyStaff("§8[§a+§8] §e" + name + " §7joined the network.", player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        event.setQuitMessage(null);

        if (!this.service.isVanished(player.getUniqueId())) {
            String name = VisibilityNames.visibleName(player.getUniqueId(), player.getName());
            notifyStaff("§8[§c-§8] §e" + name + " §7left the network.", player);
        }

        this.service.removeLocal(player);
    }

    private void notifyStaff(String message, Player subject) {
        String permission = this.settings.get().commands().joinNotify().permission();

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(subject)) {
                continue;
            }

            if (this.joinNotify.canReceive(online, permission)) {
                online.sendMessage(message);
            }
        }
    }
}
