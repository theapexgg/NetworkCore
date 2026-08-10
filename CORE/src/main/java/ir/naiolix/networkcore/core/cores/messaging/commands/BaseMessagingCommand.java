package ir.naiolix.networkcore.core.cores.messaging.commands;

import ir.naiolix.networkcore.configuration.settings.messaging.MessagingMessages;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

public abstract class BaseMessagingCommand extends AbstractCommand {

    private final Supplier<MessagingSettings> settings;
    private final MessagingMessageService messages;

    protected BaseMessagingCommand(
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages
    ) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        MessagingMessages current = this.settings.get().messages();
        String message = switch (failed) {
            case SENDER_NOT_SUPPORTED -> current.onlyPlayer();
            case NO_PERMISSION -> current.noPermission();
            case INVALID_ARGUMENT -> current.invalidArgument();
            case PLAYER_NOT_FOUND -> current.playerNotFound();
            case EXCEPTION -> current.error();
        };

        this.messages.send(sender, message);

        if (failed == Failed.INVALID_ARGUMENT) {
            help(sender);
        }
    }

    protected MessagingSettings settings() {
        return this.settings.get();
    }

    protected MessagingMessageService messageService() {
        return this.messages;
    }
}
