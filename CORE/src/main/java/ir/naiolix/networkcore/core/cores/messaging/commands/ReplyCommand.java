package ir.naiolix.networkcore.core.cores.messaging.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.messaging.PrivateMessageResult;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.service.PrivateMessageService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "reply",
    permission = "",
    description = "Reply to the last private message.",
    senderTypes = {SenderType.PLAYER}
)
public final class ReplyCommand extends BaseMessagingCommand {

    private final NetworkCorePlugin plugin;
    private final PrivateMessageService service;

    public ReplyCommand(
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
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            help(sender);
            return;
        }

        Player player = (Player) sender;
        String message = String.join(" ", arguments);

        this.service.reply(
            player.getUniqueId(),
            VisibilityNames.visibleName(player.getUniqueId(), player.getName()),
            message
        )
            .whenComplete((result, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendResult(sender, result, throwable)
            ));
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpReply());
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
            case NO_REPLY_TARGET -> messageService().send(
                sender,
                settings().messages().noReplyTarget()
            );
            case TARGET_NOT_FOUND, TARGET_VANISHED -> messageService().send(
                sender,
                settings().messages().replyTargetOffline()
            );
            case EMPTY_MESSAGE -> messageService().send(
                sender,
                settings().messages().emptyMessage()
            );
            case SENDER_MUTED -> messageService().send(sender, settings().messages().muted());
            case TARGET_IGNORING -> messageService().send(
                sender,
                settings().messages().targetIgnoring()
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
