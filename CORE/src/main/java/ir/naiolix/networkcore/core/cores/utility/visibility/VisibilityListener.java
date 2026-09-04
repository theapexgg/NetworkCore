package ir.naiolix.networkcore.core.cores.utility.visibility;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.service.JoinNotifyService;
import ir.naiolix.networkcore.util.compat.PlayerCompat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class VisibilityListener implements Listener {

    private static final long JOIN_NOTIFY_WAIT_MS = 250L;

    private final NetworkCorePlugin plugin;
    private final VisibilityService service;
    private final JoinNotifyService joinNotify;
    private final Supplier<UtilitySettings> settings;

    public VisibilityListener(
        NetworkCorePlugin plugin,
        VisibilityService service,
        JoinNotifyService joinNotify,
        Supplier<UtilitySettings> settings
    ) {
        this.plugin = plugin;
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

        this.service.preloadFuture(player.getUniqueId())
            .orTimeout(JOIN_NOTIFY_WAIT_MS, TimeUnit.MILLISECONDS)
            .whenComplete((ignored, throwable) ->
                Bukkit.getScheduler().runTask(this.plugin, () -> maybeNotifyJoin(player))
            );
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

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuitDestroy(PlayerQuitEvent event) {
        PlayerCompat.destroyForViewers(event.getPlayer());
    }

    private void maybeNotifyJoin(Player player) {
        if (!player.isOnline()) {
            return;
        }

        if (this.service.isVanished(player.getUniqueId())) {
            return;
        }

        String name = VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        notifyStaff("§8[§a+§8] §e" + name + " §7joined the network.", player);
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
