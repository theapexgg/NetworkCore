package ir.naiolix.networkcore.core.cores.messaging.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.messaging.PrivateMessageResult;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.service.PrivateMessageService;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.CommandSenderView;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "msg",
    permission = "",
    description = "Send a private network message.",
    senderTypes = {SenderType.PLAYER}
)
public final class MsgCommand extends BaseMessagingCommand {

    private final NetworkCorePlugin plugin;
    private final PrivateMessageService service;

    public MsgCommand(
        NetworkCorePlugin plugin,
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages,
        PrivateMessageService service
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        VisibilityNames.suggestNetwork(
            sender,
            PlayerCore.getInstance().players().onlinePlayers(),
            true
        ).forEach(name -> builder.addSuggest(1, name));

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player player = (Player) sender;
        String targetName = VisibilityNames.lookupName(arguments.getFirst());
        String message = String.join(" ", arguments.subList(1, arguments.size()));

        this.service.sendPrivateMessage(
            player.getUniqueId(),
            VisibilityNames.visibleName(player.getUniqueId(), player.getName()),
            targetName,
            message
        ).whenComplete((result, throwable) -> this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> sendResult(sender, result, throwable)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpMsg());
    }

    private boolean canSee(CommandSender sender, java.util.UUID targetId) {
        UtilityCore core = UtilityCore.current();

        if (core == null || core.visibility() == null) {
            return true;
        }

        return core.visibility().canContact(new CommandSenderView(sender), targetId);
    }

    private void sendResult(
        CommandSender sender,
        PrivateMessageResult result,
        Throwable throwable
    ) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        switch (result) {
            case SENT -> { }
            case EMPTY_MESSAGE -> messageService().send(
                sender,
                settings().messages().emptyMessage()
            );
            case SENDER_MUTED -> messageService().send(sender, settings().messages().muted());
            case TARGET_NOT_FOUND -> messageService().send(
                sender,
                settings().messages().playerNotFound()
            );
            case TARGET_IGNORING -> messageService().send(
                sender,
                settings().messages().targetIgnoring()
            );
            case TARGET_VANISHED -> messageService().send(
                sender,
                settings().messages().targetVanished()
            );
            case RATE_LIMITED -> messageService().send(sender, settings().messages().rateLimited());
            case SELF_MESSAGE -> messageService().send(sender, settings().messages().selfMessage());
            case TRANSPORT_UNAVAILABLE -> messageService().send(
                sender,
                settings().messages().error()
            );
            case FAILED -> messageService().send(sender, settings().messages().error());
        }
    }
}
