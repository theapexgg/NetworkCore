package ir.naiolix.networkcore.core.cores.grant.message;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

public final class GrantMessageService {

    private final ConfigurationManager configuration;
    private final MiniMessage miniMessage;

    public GrantMessageService(ConfigurationManager configuration) {
        this.configuration = configuration;
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void send(CommandSender sender, String template) {
        LegacyText.send(sender, component(placeholders(sender, prefix() + template)));
    }

    public void send(CommandSender sender, String template, Map<String, String> placeholders) {
        String parsed = prefix() + template;

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            parsed = parsed.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        LegacyText.send(sender, component(placeholders(sender, parsed)));
    }

    public String describe(Instant expiresAt) {
        if (expiresAt == null) {
            return "Permanent";
        }

        Duration remaining = Duration.between(Instant.now(), expiresAt);

        if (remaining.isNegative() || remaining.isZero()) {
            return "Expired";
        }

        long days = remaining.toDays();

        if (days > 0L) {
            return days + "d";
        }

        long hours = remaining.toHours();

        if (hours > 0L) {
            return hours + "h";
        }

        return Math.max(1L, remaining.toMinutes()) + "m";
    }

    private String placeholders(CommandSender sender, String input) {
        if (sender instanceof Player player) {
            return PlaceholderBridge.apply(player, input);
        }

        return input;
    }

    private String prefix() {
        return this.configuration.globalSettings().theme().prefix() + " ";
    }

    private Component component(String input) {
        return this.miniMessage.deserialize(input);
    }
}
