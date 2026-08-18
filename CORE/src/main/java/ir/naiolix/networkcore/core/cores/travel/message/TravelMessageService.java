package ir.naiolix.networkcore.core.cores.travel.message;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class TravelMessageService {

    private final ConfigurationManager configuration;
    private final MiniMessage miniMessage;

    public TravelMessageService(ConfigurationManager configuration) {
        this.configuration = configuration;
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void send(CommandSender sender, String template) {
        send(sender, template, Map.of());
    }

    public void send(CommandSender sender, String template, Map<String, String> replacements) {
        Component prefix = this.configuration.globalSettings().theme().prefix();
        Component message = this.miniMessage.deserialize(apply(sender, template, replacements));
        LegacyText.send(sender, prefix.append(Component.space()).append(message));
    }

    public String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private String apply(
        CommandSender sender,
        String template,
        Map<String, String> replacements
    ) {
        String result = template;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", safe(entry.getValue()));
        }

        if (sender instanceof Player player) {
            return PlaceholderBridge.apply(player, result);
        }

        return result;
    }
}
