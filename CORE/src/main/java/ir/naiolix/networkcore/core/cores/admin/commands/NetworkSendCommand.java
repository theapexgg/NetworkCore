package ir.naiolix.networkcore.core.cores.admin.commands;

import ir.naiolix.networkcore.core.cores.admin.service.NetworkSendService;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;

@CommandSpec(
    name = "send",
    permission = "networkcore.network.send",
    description = "Send a player to a server.",
    senderTypes = {SenderType.ALL}
)
public final class NetworkSendCommand extends AbstractCommand {

    private final NetworkSendService sends;

    public NetworkSendCommand(NetworkSendService sends) {
        this.sends = sends;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() == 1) {
            VisibilityNames.suggestNetwork(
                sender,
                PlayerCore.getInstance().players().onlinePlayers(),
                false
            ).forEach(name -> builder.addSuggest(1, name));
        }

        if (arguments.size() == 2) {
            PlayerCore.getInstance().servers().servers()
                .stream()
                .filter(server -> server.publiclyVisible())
                .map(server -> server.displayName())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(name -> builder.addSuggest(2, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            help(sender);
            return;
        }

        Optional<String> server = PlayerCore.getInstance().servers().resolveInput(arguments.get(1));

        if (server.isEmpty()) {
            sender.sendMessage("§cThat server is not available.");
            return;
        }

        this.sends.send(sender, arguments.get(0), server.get());
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        help(sender);
    }

    @Override
    public void help(CommandSender sender) {
        sender.sendMessage("§7Use §e/send <player> <server>§7");
    }
}
