package ir.naiolix.networkcore.core.cores.report.message;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class ReportMessageService {

    private static final String PREFIX = "<dark_gray>[<gold><bold>NETWORK</bold><dark_gray>] <gray>"
        + "</gold> <gray>›</gray> ";

    private final MiniMessage miniMessage;

    public ReportMessageService() {
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void send(CommandSender sender, String template) {
        LegacyText.send(sender, component(sender, template));
    }

    public void send(CommandSender sender, String template, Map<String, String> replacements) {
        LegacyText.send(sender, component(sender, apply(template, replacements)));
    }

    public Component component(String template) {
        return this.miniMessage.deserialize(PREFIX + template);
    }

    public Component component(CommandSender sender, String template) {
        return this.miniMessage.deserialize(parse(sender, PREFIX + template));
    }

    public Component raw(String template) {
        return this.miniMessage.deserialize(template);
    }

    public String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private String apply(String template, Map<String, String> replacements) {
        String result = template;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", safe(entry.getValue()));
        }

        return result;
    }


    private String parse(CommandSender sender, String input) {
        if (sender instanceof Player player) {
            return PlaceholderBridge.apply(player, input);
        }

        return input;
    }
}
