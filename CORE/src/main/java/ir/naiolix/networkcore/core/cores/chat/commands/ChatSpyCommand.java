package ir.naiolix.networkcore.core.cores.chat.commands;

import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "chatspy",
    permission = "networkcore.chat.spy",
    description = "Toggle chat spy metadata.",
    senderTypes = {SenderType.PLAYER}
)
public final class ChatSpyCommand extends BaseChatCommand {

    public ChatSpyCommand(
        Supplier<ChatSettings> settings,
        ChatMessageService messages,
        ChatService chatService
    ) {
        super(settings, value -> value.commands().chatSpy(), messages, chatService);
    }

    @Override
    protected void executeChat(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        boolean enabled = chatService().toggleSpy(player);
        String message = enabled
            ? settings().messages().chatSpyEnabled()
            : settings().messages().chatSpyDisabled();

        messages().send(sender, message);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpChatSpy());
    }
}
