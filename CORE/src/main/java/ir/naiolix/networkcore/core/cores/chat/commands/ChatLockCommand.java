package ir.naiolix.networkcore.core.cores.chat.commands;

import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "chatlock",
    permission = "networkcore.chat.lock",
    description = "Lock or unlock public chat.",
    senderTypes = {SenderType.ALL}
)
public final class ChatLockCommand extends BaseChatCommand {

    public ChatLockCommand(
        Supplier<ChatSettings> settings,
        ChatMessageService messages,
        ChatService chatService
    ) {
        super(settings, value -> value.commands().chatLock(), messages, chatService);
    }

    @Override
    protected void executeChat(CommandSender sender, List<String> arguments) {
        boolean locked;

        if (arguments.isEmpty()) {
            locked = chatService().toggleLock();
        } else {
            Boolean parsed = parse(arguments.get(0));

            if (parsed == null) {
                failed(sender, arguments, Failed.INVALID_ARGUMENT);
                return;
            }

            locked = parsed;
            chatService().setLock(locked);
        }

        String message = locked
            ? settings().messages().chatLockEnabled()
            : settings().messages().chatLockDisabled();
        messages().send(sender, message);
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "on")
            .addSuggest(1, "off")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpChatLock());
    }

    private Boolean parse(String input) {
        return switch (input.toLowerCase()) {
            case "on", "true", "enable", "enabled" -> true;
            case "off", "false", "disable", "disabled" -> false;
            default -> null;
        };
    }
}
