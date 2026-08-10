package ir.naiolix.networkcore.core.cores.utility.visibility;

import org.bukkit.command.CommandSender;

public record CommandSenderView(CommandSender sender) {

    public boolean hasPermission(String permission) {
        return this.sender != null && this.sender.hasPermission(permission);
    }
}
