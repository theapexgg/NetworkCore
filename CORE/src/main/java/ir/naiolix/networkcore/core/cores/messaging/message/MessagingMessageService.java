package ir.naiolix.networkcore.core.cores.messaging.message;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

/**
 * Messaging lines are self-contained (Apex {@code PM »} channel style).
 * Do not prepend the global NetworkCore theme prefix.
 */
public final class MessagingMessageService {

    private final MiniMessage miniMessage;

    public MessagingMessageService(ir.naiolix.networkcore.configuration.ConfigurationManager ignored) {
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void send(CommandSender sender, String template) {
        send(sender, template, Map.of());
    }

    public void send(CommandSender sender, String template, Map<String, String> replacements) {
        LegacyText.send(sender, this.miniMessage.deserialize(apply(sender, template, replacements)));
    }

    public Component render(String template, Map<String, String> replacements) {
        return this.miniMessage.deserialize(apply(null, template, replacements));
    }

    public String userText(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized
            .replace("\\", "\\\\")
            .replace("<", "\\<");
    }

    private String apply(
        CommandSender sender,
        String template,
        Map<String, String> replacements
    ) {
        String result = template;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        if (sender instanceof Player player) {
            return PlaceholderBridge.apply(player, result);
        }

        return result;
    }
}
