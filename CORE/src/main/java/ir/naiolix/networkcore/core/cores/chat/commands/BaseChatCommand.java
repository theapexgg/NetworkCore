package ir.naiolix.networkcore.core.cores.chat.commands;

import ir.naiolix.networkcore.configuration.settings.chat.ChatCommandState;
import ir.naiolix.networkcore.configuration.settings.chat.ChatMessages;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class BaseChatCommand extends AbstractCommand {

    private final Supplier<ChatSettings> settings;
    private final Function<ChatSettings, ChatCommandState> commandState;
    private final ChatMessageService messages;
    private final ChatService chatService;

    protected BaseChatCommand(
        Supplier<ChatSettings> settings,
        Function<ChatSettings, ChatCommandState> commandState,
        ChatMessageService messages,
        ChatService chatService
    ) {
        this.settings = settings;
        this.commandState = commandState;
        this.messages = messages;
        this.chatService = chatService;
    }

    @Override
    public final void execute(CommandSender sender, List<String> arguments) {
        if (!state().enabled()) {
            this.messages.send(sender, settings().messages().commandDisabled());
            return;
        }

        executeChat(sender, arguments);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        ChatMessages current = settings().messages();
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

    protected abstract void executeChat(CommandSender sender, List<String> arguments);

    protected ChatSettings settings() {
        return this.settings.get();
    }

    protected ChatMessageService messages() {
        return this.messages;
    }

    protected ChatService chatService() {
        return this.chatService;
    }

    protected ChatCommandState state() {
        return this.commandState.apply(settings());
    }

    protected Map<String, String> pair(String key, String value) {
        return Map.of(key, value);
    }
}
