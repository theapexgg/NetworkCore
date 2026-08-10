package ir.naiolix.networkcore.libraries.command;

import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.ProxiedCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;

public final class CommandSenderResolver {

    public SenderType resolve(CommandSender sender) {
        if (sender instanceof Player) {
            return SenderType.PLAYER;
        }

        if (sender instanceof RemoteConsoleCommandSender) {
            return SenderType.RCON;
        }

        if (sender instanceof ConsoleCommandSender) {
            return SenderType.CONSOLE;
        }

        if (sender instanceof BlockCommandSender) {
            return SenderType.COMMAND_BLOCK;
        }

        if (sender instanceof ProxiedCommandSender) {
            return SenderType.PROXY;
        }

        return SenderType.ALL;
    }
}
