package ir.naiolix.networkcore.core.cores.player.message;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class PlayerMessageService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
        .ofPattern("M/d/yyyy")
        .withZone(ZoneId.systemDefault());

    private final ConfigurationManager configuration;
    private final MiniMessage miniMessage;

    public PlayerMessageService(ConfigurationManager configuration) {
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

    public String formatInstant(Instant instant) {
        if (instant == null) {
            return "never";
        }

        return TIME_FORMAT.format(instant);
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
