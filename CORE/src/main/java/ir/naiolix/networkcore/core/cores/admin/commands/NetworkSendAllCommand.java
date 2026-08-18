package ir.naiolix.networkcore.core.cores.admin.commands;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.common.payload.NetworkServerSendAllPayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;

@CommandSpec(
    name = "sendall",
    permission = "networkcore.network.sendall",
    description = "Send this server's players to another server.",
    senderTypes = {SenderType.ALL}
)
public final class NetworkSendAllCommand extends AbstractCommand {

    private final NetworkService network;
    private final MiniMessage miniMessage;

    public NetworkSendAllCommand(NetworkService network) {
        this.network = network;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() == 1) {
            PlayerCore.getInstance().servers().servers()
                .stream()
                .filter(server -> server.publiclyVisible())
                .map(server -> server.displayName())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(name -> builder.addSuggest(1, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            help(sender);
            return;
        }

        Optional<String> target = PlayerCore.getInstance().servers().resolveInput(arguments.get(0));

        if (target.isEmpty()) {
            send(sender, "<red>That server is not available.</red>");
            return;
        }

        NetworkServerSendAllPayload payload = new NetworkServerSendAllPayload(
            PayloadKind.NETWORK_SERVER_SEND_ALL,
            this.network.localServer().nodeId(),
            target.get(),
            sender.getName(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        );
        send(sender, "<gray>Sending this server to <yellow>"
            + safe(PlayerCore.getInstance().servers().displayName(target.get()))
            + "</yellow>.</gray>");
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        help(sender);
    }

    @Override
    public void help(CommandSender sender) {
        send(sender, "<gray>Use <yellow>/sendall <server></yellow></gray>");
    }

    private void send(CommandSender sender, String message) {
        LegacyText.send(sender, this.miniMessage.deserialize(message));
    }

    private String safe(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }
}
