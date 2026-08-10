package ir.naiolix.networkcore.core.cores.chat.commands;

import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "clearchat",
    permission = "networkcore.chat.clear",
    description = "Clear public chat.",
    senderTypes = {SenderType.ALL}
)
public final class ClearChatCommand extends BaseChatCommand {

    public ClearChatCommand(
        Supplier<ChatSettings> settings,
        ChatMessageService messages,
        ChatService chatService
    ) {
        super(settings, value -> value.commands().clearChat(), messages, chatService);
    }

    @Override
    protected void executeChat(CommandSender sender, List<String> arguments) {
        chatService().clearChat(sender);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpClearChat());
    }
}
