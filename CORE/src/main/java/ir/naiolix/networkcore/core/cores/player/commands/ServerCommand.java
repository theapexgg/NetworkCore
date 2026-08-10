package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.policy.ServerAccessPolicy;
import ir.naiolix.networkcore.core.cores.player.server.ServerRegistry;
import ir.naiolix.networkcore.core.cores.player.service.ServerTransferService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "server",
    permission = "networkcore.command.server",
    description = "Send yourself to another network server.",
    senderTypes = {SenderType.PLAYER}
)
public final class ServerCommand extends BasePlayerCommand {

    private final ServerTransferService transferService;
    private final ServerRegistry serverRegistry;
    private final ServerAccessPolicy accessPolicy;

    public ServerCommand(
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages,
        ServerTransferService transferService,
        ServerRegistry serverRegistry,
        ServerAccessPolicy accessPolicy
    ) {
        super(settings, messages);
        this.transferService = transferService;
        this.serverRegistry = serverRegistry;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        this.serverRegistry.servers()
            .stream()
            .filter(server -> this.accessPolicy.canSee(sender, server.serverId()))
            .forEach(server -> builder.addSuggest(1, server.displayName()));

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() != 1) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player player = (Player) sender;
        String input = arguments.getFirst();
        String serverId = this.serverRegistry.resolveInput(input).orElse(input);

        if (!this.transferService.isKnown(serverId)) {
            messageService().send(sender, settings().messages().serverUnknown());
            return;
        }

        if (!this.accessPolicy.canAccess(sender, serverId)) {
            messageService().send(sender, settings().messages().transferDenied());
            return;
        }

        if (this.transferService.isCurrentServer(serverId)) {
            messageService().send(
                sender,
                settings().messages().serverCurrent(),
                Map.of("server", this.serverRegistry.displayName(serverId))
            );
            return;
        }

        this.transferService.request(player, serverId, true);
        messageService().send(
            sender,
            settings().messages().transferRequested(),
            Map.of("server", this.serverRegistry.displayName(serverId))
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpServer());
    }
}
