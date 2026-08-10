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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "slowchat",
    permission = "networkcore.chat.slow",
    description = "Change public chat slow mode.",
    senderTypes = {SenderType.ALL}
)
public final class SlowChatCommand extends BaseChatCommand {

    public SlowChatCommand(
        Supplier<ChatSettings> settings,
        ChatMessageService messages,
        ChatService chatService
    ) {
        super(settings, value -> value.commands().slowChat(), messages, chatService);
    }

    @Override
    protected void executeChat(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String input = arguments.get(0);

        if (input.equalsIgnoreCase("off") || input.equalsIgnoreCase("reset")) {
            chatService().setSlowMode(Duration.ZERO);
            messages().send(sender, settings().messages().slowChatDisabled());
            return;
        }

        int seconds = parseSeconds(input);

        if (seconds < 0) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        chatService().setSlowMode(Duration.ofSeconds(seconds));
        messages().send(sender, settings().messages().slowChatSet(), Map.of(
            "seconds",
            Integer.toString(seconds)
        ));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "off")
            .addSuggest(1, "3")
            .addSuggest(1, "5")
            .addSuggest(1, "10")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpSlowChat());
    }

    private int parseSeconds(String input) {
        try {
            return Math.max(0, Integer.parseInt(input));
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
