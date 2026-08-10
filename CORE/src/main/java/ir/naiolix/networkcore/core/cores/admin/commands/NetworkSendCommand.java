package ir.naiolix.networkcore.core.cores.admin.commands;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendPayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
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
    name = "send",
    permission = "networkcore.network.send",
    description = "Send a player to a server.",
    senderTypes = {SenderType.ALL}
)
public final class NetworkSendCommand extends AbstractCommand {

    private final NetworkService network;
    private final MiniMessage miniMessage;

    public NetworkSendCommand(NetworkService network) {
        this.network = network;
        this.miniMessage = MiniMessage.miniMessage();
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

        Optional<NetworkPlayerSnapshot> player = PlayerCore.getInstance()
            .players()
            .findOnline(VisibilityNames.lookupName(arguments.get(0)))
            .toCompletableFuture()
            .getNow(Optional.empty());

        if (player.isEmpty()) {
            send(sender, "<red>That player is not online on the network.</red>");
            return;
        }

        Optional<String> server = PlayerCore.getInstance().servers().resolveInput(arguments.get(1));

        if (server.isEmpty()) {
            send(sender, "<red>That server is not available.</red>");
            return;
        }

        NetworkPlayerSendPayload payload = new NetworkPlayerSendPayload(
            PayloadKind.NETWORK_PLAYER_SEND,
            player.get().uniqueId().toString(),
            player.get().name(),
            server.get(),
            sender.getName(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        );
        send(sender, "<gray>Sending <yellow>" + safe(VisibilityNames.visibleName(
            player.get().uniqueId(),
            player.get().name()
        )) + "</yellow> to "
            + "<yellow>" + safe(PlayerCore.getInstance().servers().displayName(server.get()))
            + "</yellow>.</gray>");
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        help(sender);
    }

    @Override
    public void help(CommandSender sender) {
        send(sender, "<gray>Use <yellow>/send <player> <server></yellow></gray>");
    }

    private void send(CommandSender sender, String message) {
        sender.sendMessage(this.miniMessage.deserialize(message));
    }

    private String safe(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }
}
