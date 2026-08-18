package ir.naiolix.networkcore.core.cores.punishment.message;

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

public final class PunishmentMessageService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
        .ofPattern("M/d/yyyy")
        .withZone(ZoneId.systemDefault());

    private final ConfigurationManager configuration;
    private final MiniMessage miniMessage;

    public PunishmentMessageService(ConfigurationManager configuration) {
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

    public Component component(String template, Map<String, String> replacements) {
        return this.miniMessage.deserialize(apply(null, template, replacements));
    }

    public String plain(String template, Map<String, String> replacements) {
        return apply(null, template, replacements)
            .replaceAll("<[^>]+>", "")
            .replace("\\n", "\n");
    }

    public String formatInstant(Instant instant) {
        if (instant == null) {
            return "permanent";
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
