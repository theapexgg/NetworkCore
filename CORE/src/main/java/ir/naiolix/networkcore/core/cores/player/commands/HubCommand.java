package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.service.ServerTransferService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "hub",
    permission = "",
    description = "Send yourself to the hub server.",
    senderTypes = {SenderType.PLAYER}
)
public class HubCommand extends BasePlayerCommand {

    private final ServerTransferService transferService;

    public HubCommand(
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages,
        ServerTransferService transferService
    ) {
        super(settings, messages);
        this.transferService = transferService;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        String hubServer = settings().network().hubServer();

        this.transferService.request(player, hubServer, false);
        messageService().send(
            sender,
            settings().messages().transferRequested(),
            Map.of("server", hubServer)
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpHub());
    }
}
