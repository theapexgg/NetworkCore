package ir.naiolix.networkcore.core.cores.punishment.listener;

import org.bukkit.event.player.AsyncPlayerChatEvent;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import ir.naiolix.networkcore.core.cores.punishment.service.DurationFormatter;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.core.cores.punishment.utils.TargetKeyFactory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.plugin.Plugin;

import java.net.InetAddress;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class PunishmentListener implements Listener {

    private final Plugin plugin;
    private final PunishmentServiceImpl service;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;

    public PunishmentListener(
        Plugin plugin,
        PunishmentServiceImpl service,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages
    ) {
        this.plugin = plugin;
        this.service = service;
        this.settings = settings;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!this.settings.get().policy().blockChatWhenMuted()) {
            return;
        }

        ActivePunishment mute = this.service
            .activePlayer(event.getPlayer().getUniqueId(), PunishmentType.MUTE)
            .orElse(null);

        if (mute == null) {
            return;
        }

        event.setCancelled(true);
        this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> this.messages.send(event.getPlayer(), settings().messages().mutedChat(), Map.of(
                "reason", mute.reason(),
                "duration", DurationFormatter.describe(mute.expiresAt())
            ))
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent event) {
        if (this.settings.get().policy().enforceLoginBans() && !apexOwnsJail()) {
            handleBan(event);
        }

        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            return;
        }

        handlePlayerBlacklist(event);

        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            return;
        }

        if (this.settings.get().policy().enforceIpBlacklist()) {
            handleIpBlacklist(event);
        }
    }

    private void handleBan(PlayerLoginEvent event) {
        if (!shouldEnforceBanOnThisServer()) {
            return;
        }

        Optional<ActivePunishment> active = this.service.activePlayer(
            event.getPlayer().getUniqueId(),
            PunishmentType.BAN
        );

        active.ifPresent(punishment -> event.disallow(
            PlayerLoginEvent.Result.KICK_BANNED,
            this.messages.plain(settings().messages().bannedLogin(), Map.of(
                "reason", punishment.reason(),
                "expiry", this.messages.formatInstant(punishment.expiresAt())
            ))
        ));
    }

    private void handlePlayerBlacklist(PlayerLoginEvent event) {
        Optional<ActivePunishment> active = this.service.activePlayer(
            event.getPlayer().getUniqueId(),
            PunishmentType.BLACKLIST
        );

        active.ifPresent(punishment -> event.disallow(
            PlayerLoginEvent.Result.KICK_BANNED,
            this.messages.plain(settings().messages().blacklistedLogin(), Map.of())
        ));
    }

    private void handleIpBlacklist(PlayerLoginEvent event) {
        InetAddress address = event.getAddress();

        if (address == null) {
            return;
        }

        String targetKey = TargetKeyFactory.ip(address.getHostAddress());
        Optional<ActivePunishment> active = this.service.activeTarget(
            targetKey,
            PunishmentType.BLACKLIST
        );

        active.ifPresent(punishment -> event.disallow(
            PlayerLoginEvent.Result.KICK_BANNED,
            this.messages.plain(settings().messages().blacklistedLogin(), Map.of())
        ));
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

    private boolean apexOwnsJail() {
        return this.plugin.getServer().getPluginManager().getPlugin("ApexCore") != null;
    }

    private PunishmentSettings settings() {
        return this.settings.get();
    }
}
