package ir.naiolix.networkcore.core.cores.staff.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import net.luckperms.api.event.EventBus;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Tracks known staff UUIDs from local online perms and already-loaded LuckPerms users.
 * Never calls loadUser for network-wide scans.
 */
public final class StaffRosterService implements Listener {

    private final NetworkCorePlugin plugin;
    private final LuckPermsHook luckPerms;
    private final Supplier<StaffSettings> settings;
    private final Set<UUID> staffIds = ConcurrentHashMap.newKeySet();
    private EventSubscription<?> recalculateSubscription;

    public StaffRosterService(
        NetworkCorePlugin plugin,
        LuckPermsHook luckPerms,
        Supplier<StaffSettings> settings
    ) {
        this.plugin = plugin;
        this.luckPerms = luckPerms;
        this.settings = settings;
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
        EventBus bus = this.luckPerms.api().getEventBus();
        this.recalculateSubscription = bus.subscribe(
            this.plugin,
            UserDataRecalculateEvent.class,
            this::onRecalculate
        );
        for (Player player : Bukkit.getOnlinePlayers()) {
            refresh(player);
        }
    }

    public void stop() {
        HandlerList.unregisterAll(this);
        EventSubscription<?> subscription = this.recalculateSubscription;
        this.recalculateSubscription = null;
        if (subscription != null) {
            subscription.close();
        }
        this.staffIds.clear();
    }

    public Set<UUID> staffIds() {
        return Set.copyOf(this.staffIds);
    }

    public boolean isStaff(UUID uniqueId) {
        return this.staffIds.contains(uniqueId);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Keep known staff UUIDs for network /stafflist while they are online elsewhere.
        refresh(event.getPlayer());
    }

    private void onRecalculate(UserDataRecalculateEvent event) {
        User user = event.getUser();
        Bukkit.getScheduler().runTask(this.plugin, () -> applyUser(user.getUniqueId(), user));
    }

    private void refresh(Player player) {
        if (player.isOp() || hasStaffPermission(player)) {
            this.staffIds.add(player.getUniqueId());
            return;
        }

        User loaded = this.luckPerms.api().getUserManager().getUser(player.getUniqueId());
        if (loaded != null) {
            applyUser(player.getUniqueId(), loaded);
            return;
        }

        this.staffIds.remove(player.getUniqueId());
    }

    private void applyUser(UUID uniqueId, User user) {
        if (hasStaffPermission(user)) {
            this.staffIds.add(uniqueId);
        } else {
            this.staffIds.remove(uniqueId);
        }
    }

    private boolean hasStaffPermission(Player player) {
        return staffPermissions().stream().anyMatch(player::hasPermission);
    }

    private boolean hasStaffPermission(User user) {
        return staffPermissions().stream()
            .anyMatch(permission -> user.getCachedData()
                .getPermissionData()
                .checkPermission(permission)
                .asBoolean());
    }

    private List<String> staffPermissions() {
        return List.of(
            this.settings.get().commands().receiveStaffPermission(),
            this.settings.get().commands().receiveAdminPermission(),
            this.settings.get().commands().receiveAlertPermission(),
            this.settings.get().commands().staffChatPermission(),
            this.settings.get().commands().adminChatPermission(),
            this.settings.get().commands().staffListPermission()
        ).stream()
            .filter(permission -> permission != null && !permission.isBlank())
            .distinct()
            .toList();
    }
}
