package ir.naiolix.networkcore.core.cores.staff.util;

import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public record CommandSenderIdentity(UUID uniqueId, String name) {

    private static final UUID CONSOLE_ID = new UUID(0L, 0L);

    public static CommandSenderIdentity resolve(CommandSender sender) {
        if (sender instanceof Player player) {
            return new CommandSenderIdentity(
                player.getUniqueId(),
                VisibilityNames.visibleName(player.getUniqueId(), player.getName())
            );
        }

        return new CommandSenderIdentity(CONSOLE_ID, sender.getName());
    }
}
