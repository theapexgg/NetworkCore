package ir.naiolix.networkcore.core.cores.travel.service;

import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;

public record PendingTeleport(
    String name,
    Location start,
    BukkitTask task
) {
}
