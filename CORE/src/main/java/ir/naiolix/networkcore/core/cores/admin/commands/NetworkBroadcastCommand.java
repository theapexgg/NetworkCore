package ir.naiolix.networkcore.core.cores.admin.commands;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.core.cores.admin.service.NetworkBroadcastService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

import java.util.List;

@CommandSpec(
    name = "broadcast",
    aliases = {"bc"},
    permission = "networkcore.network.broadcast",
    description = "Broadcast a message to every player on the network.",
    senderTypes = {SenderType.ALL}
)
public final class NetworkBroadcastCommand extends AbstractCommand {

    private final NetworkBroadcastService broadcasts;
    private final MiniMessage miniMessage;

    public NetworkBroadcastCommand(NetworkBroadcastService broadcasts) {
        this.broadcasts = broadcasts;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            help(sender);
            return;
        }

        this.broadcasts.publishRaw(sender, String.join(" ", arguments));
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        help(sender);
    }

    @Override
    public void help(CommandSender sender) {
        send(sender, "<gray>Use <yellow>/broadcast <message></yellow> or <yellow>/bc</yellow>.</gray>");
    }

    private void send(CommandSender sender, String message) {
        LegacyText.send(sender, this.miniMessage.deserialize(message));
    }
}
