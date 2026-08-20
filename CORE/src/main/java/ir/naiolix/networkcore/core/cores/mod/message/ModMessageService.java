package ir.naiolix.networkcore.core.cores.mod.message;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class ModMessageService {

    private static final String PREFIX = "<dark_gray>[<gold><bold>NETWORK</bold><dark_gray>] <gray>"
        + "</gold> <gray>›</gray> ";

    private final MiniMessage miniMessage;

    public ModMessageService() {
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void send(CommandSender sender, String template) {
        LegacyText.send(sender, this.miniMessage.deserialize(parse(sender, PREFIX + template)));
    }

    public void send(CommandSender sender, String template, Map<String, String> placeholders) {
        String parsed = template;

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            parsed = parsed.replace("{" + entry.getKey() + "}", safe(entry.getValue()));
        }

        send(sender, parsed);
    }

    private String parse(CommandSender sender, String input) {
        if (sender instanceof Player player) {
            return PlaceholderBridge.apply(player, input);
        }

        return input;
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
