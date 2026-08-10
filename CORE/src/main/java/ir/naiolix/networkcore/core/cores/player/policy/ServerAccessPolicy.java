package ir.naiolix.networkcore.core.cores.player.policy;

import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import org.bukkit.command.CommandSender;

import java.util.Locale;
import java.util.function.Supplier;

public final class ServerAccessPolicy {

    private final Supplier<PlayerSettings> settings;

    public ServerAccessPolicy(Supplier<PlayerSettings> settings) {
        this.settings = settings;
    }

    public boolean canSee(CommandSender sender, String serverId) {
        if (!isHidden(serverId)) {
            return true;
        }

        String permission = this.settings.get().network().hiddenBypassPermission();
        return permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    public boolean canAccess(CommandSender sender, String serverId) {
        return canSee(sender, serverId);
    }

    private boolean isHidden(String serverId) {
        String normalized = serverId.toLowerCase(Locale.ROOT);

        return this.settings.get().network().hiddenServers()
            .stream()
            .map(value -> value.toLowerCase(Locale.ROOT))
            .anyMatch(normalized::equals);
    }
}
