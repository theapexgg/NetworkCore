package ir.naiolix.networkcore.libraries.command.permission;

import org.bukkit.command.CommandSender;

public interface CommandPermissionService {

    boolean hasPermission(CommandSender sender, String permission);
}
