package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "ping",
    permission = "",
    description = "Show your current ping.",
    senderTypes = {SenderType.PLAYER}
)
public final class PingCommand extends BasePlayerCommand {

    public PingCommand(Supplier<PlayerSettings> settings, PlayerMessageService messages) {
        super(settings, messages);
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        messageService().send(
            sender,
            settings().messages().ping(),
            Map.of("ping", Integer.toString(PlayerCompat.ping(player)))
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpPing());
    }
}
