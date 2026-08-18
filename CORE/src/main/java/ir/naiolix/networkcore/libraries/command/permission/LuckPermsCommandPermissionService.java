package ir.naiolix.networkcore.libraries.command.permission;

import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class LuckPermsCommandPermissionService implements CommandPermissionService {

    private final LuckPermsHook luckPerms;

    public LuckPermsCommandPermissionService(LuckPermsHook luckPerms) {
        this.luckPerms = luckPerms;
    }

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        if (permission == null || permission.isBlank()) {
            return true;
        }

        if (sender instanceof Player player) {
            if (!this.luckPerms.isLoaded()) {
                return sender.hasPermission(permission);
            }

            return this.luckPerms.hasPermission(player.getUniqueId(), permission);
        }

        return sender.hasPermission(permission);
    }
}
