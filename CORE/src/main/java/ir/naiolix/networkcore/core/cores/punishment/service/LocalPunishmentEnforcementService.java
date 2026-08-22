package ir.naiolix.networkcore.core.cores.punishment.service;

import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.punishment.cache.ActivePunishmentCache;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class LocalPunishmentEnforcementService {

    private final Plugin plugin;
    private final ActivePunishmentCache cache;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;

    public LocalPunishmentEnforcementService(
        Plugin plugin,
        ActivePunishmentCache cache,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages
    ) {
        this.plugin = plugin;
        this.cache = cache;
        this.settings = settings;
        this.messages = messages;
    }

    public void enforceCreated(ActivePunishment punishment) {
        if (punishment.targetId() == null) {
            return;
        }

        Player player = Bukkit.getPlayer(punishment.targetId());

        if (player == null) {
            return;
        }

        if (punishment.type() == PunishmentType.BAN) {
            if (apexOwnsJail() || !shouldEnforceBanOnThisServer()) {
                return;
            }

            runOnlineBanJailCommands(player, punishment);
            kickWhenNoJailHook(player, punishment);
        }

        if (punishment.type() == PunishmentType.BLACKLIST) {
            kick(player, punishment);
        }

        if (punishment.type() == PunishmentType.KICK) {
            kick(player, punishment);
        }
    }

    public void kick(Player player, ActivePunishment punishment) {
        Bukkit.getScheduler().runTask(this.plugin, () -> PlayerCompat.kick(player,
            this.messages.component(
                "<red>{type}</red>\n<gray>Reason: <white>{reason}</white>",
                Map.of("type", punishment.type().name(), "reason", punishment.reason())
            )
        ));
    }

    public boolean muted(UUID playerId) {
        return this.cache.active(playerId, PunishmentType.MUTE).isPresent();
    }

    public Optional<ActivePunishment> mute(UUID playerId) {
        return this.cache.active(playerId, PunishmentType.MUTE);
    }

    private boolean apexOwnsJail() {
        return this.plugin.getServer().getPluginManager().getPlugin("ApexCore") != null;
    }

    private boolean shouldEnforceBanOnThisServer() {
        String mode = this.settings.get().policy().banScopeMode();

        if (mode == null || mode.equalsIgnoreCase("GLOBAL")) {
            return true;
        }

        String server = NetworkCore.getInstance().service().localServer().nodeId();
        String normalized = normalize(server);

        if (mode.equalsIgnoreCase("SELECTED")) {
            return this.settings.get().policy().banEnforcedServers().stream()
                .map(this::normalize)
                .anyMatch(normalized::equals);
        }

        if (mode.equalsIgnoreCase("EXCLUDE")) {
            return this.settings.get().policy().banExemptServers().stream()
                .map(this::normalize)
                .noneMatch(normalized::equals);
        }

        return true;
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private void runOnlineBanJailCommands(Player player, ActivePunishment punishment) {
        Bukkit.getScheduler().runTask(this.plugin, () -> {
            for (String command : this.settings.get().policy().onlineBanJailCommands()) {
                String parsed = command
                    .replace("{player}", player.getName())
                    .replace("{uuid}", player.getUniqueId().toString())
                    .replace("{reason}", punishment.reason())
                    .replace("{punishment}", punishment.id().toString());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
            }
        });
    }

    private void kickWhenNoJailHook(Player player, ActivePunishment punishment) {
        if (!this.settings.get().policy().onlineBanJailCommands().isEmpty()) {
            return;
        }

        kick(player, punishment);
    }
}
