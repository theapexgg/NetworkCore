package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.service.ServerTransferService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "lobby",
    permission = "",
    description = "Send yourself to the hub server.",
    senderTypes = {SenderType.PLAYER}
)
public final class LobbyCommand extends HubCommand {

    public LobbyCommand(
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages,
        ServerTransferService transferService
    ) {
        super(settings, messages, transferService);
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpHub());
    }
}
