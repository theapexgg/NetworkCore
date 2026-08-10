package ir.naiolix.networkcore.core.cores.travel.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.model.TravelDestination;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class TeleportService {

    private final NetworkCorePlugin plugin;
    private final Supplier<TravelSettings> settings;
    private final TravelMessageService messages;
    private final Map<UUID, PendingTeleport> pending;

    public TeleportService(
        NetworkCorePlugin plugin,
        Supplier<TravelSettings> settings,
        TravelMessageService messages
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.pending = new ConcurrentHashMap<>();
    }

    public void teleport(Player player, TravelDestination destination) {
        java.util.Optional<Location> optionalLocation = destination.location().toBukkit();

        if (optionalLocation.isEmpty()) {
            this.messages.send(player, "<red>That world is not loaded on this server.");
            return;
        }

        Location location = optionalLocation.get();

        cancel(player.getUniqueId(), false);
        Duration delay = this.settings.get().policy().teleportDelay();

        if (delay.isZero() || delay.isNegative()) {
            perform(player, destination.displayName(), location);
            return;
        }

        int seconds = (int) Math.max(1L, delay.toSeconds());
        this.messages.send(player, settings().messages().teleportStart(), Map.of(
            "seconds", String.valueOf(seconds)
        ));
        BukkitTask task = this.plugin.getServer().getScheduler().runTaskLater(
            this.plugin,
            () -> complete(player.getUniqueId(), destination.displayName(), location),
            seconds * 20L
        );
        this.pending.put(player.getUniqueId(), new PendingTeleport(
            destination.displayName(),
            player.getLocation().clone(),
            task
        ));
    }

    public void handleMove(PlayerMoveEvent event) {
        if (!settings().policy().cancelOnMove()) {
            return;
        }

        PendingTeleport current = this.pending.get(event.getPlayer().getUniqueId());

        if (current == null || sameBlock(current.start(), event.getTo())) {
            return;
        }

        cancel(event.getPlayer().getUniqueId(), true);
        this.messages.send(event.getPlayer(), settings().messages().teleportCancelled());
    }

    public void cancel(UUID playerId) {
        cancel(playerId, true);
    }

    public void cancelAll() {
        for (UUID playerId : Set.copyOf(this.pending.keySet())) {
            cancel(playerId, false);
        }
    }

    private void complete(UUID playerId, String name, Location location) {
        this.pending.remove(playerId);
        Player player = this.plugin.getServer().getPlayer(playerId);

        if (player == null) {
            return;
        }

        perform(player, name, location);
    }

    private void perform(Player player, String name, Location location) {
        player.teleport(location);
        this.messages.send(player, settings().messages().teleportDone(), Map.of("name", name));
    }

    private void cancel(UUID playerId, boolean cancelTask) {
        PendingTeleport current = this.pending.remove(playerId);

        if (current != null && cancelTask) {
            current.task().cancel();
        }
    }

    private boolean sameBlock(Location first, Location second) {
        return first.getWorld() == second.getWorld()
            && first.getBlockX() == second.getBlockX()
            && first.getBlockY() == second.getBlockY()
            && first.getBlockZ() == second.getBlockZ();
    }

    private TravelSettings settings() {
        return this.settings.get();
    }
}
