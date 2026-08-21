package ir.naiolix.networkcore.util.compat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class LegacyText {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
        .character(ChatColor.COLOR_CHAR)
        .build();

    private LegacyText() {
    }

    public static String serialize(Component component) {
        return component == null ? "" : LEGACY.serialize(component);
    }

    public static String miniMessage(String input) {
        return serialize(MINI_MESSAGE.deserialize(input == null ? "" : input));
    }

    public static String plainLegacy(String input) {
        String stripped = ChatColor.stripColor(input == null ? "" : input);
        return stripped == null ? "" : stripped;
    }

    public static String inventoryTitle(String miniMessage) {
        return limit(miniMessage(miniMessage), 32);
    }

    public static String inventoryTitle(Component component) {
        return limit(serialize(component), 32);
    }

    public static String limit(String input, int maxLength) {
        if (input == null || maxLength <= 0) {
            return "";
        }

        if (input.length() <= maxLength) {
            return input;
        }

        String limited = input.substring(0, maxLength);
        if (!limited.isEmpty() && limited.charAt(limited.length() - 1) == ChatColor.COLOR_CHAR) {
            limited = limited.substring(0, limited.length() - 1);
        }
        return limited;
    }

    public static void send(CommandSender sender, Component component) {
        if (sender == null || component == null) {
            return;
        }

        String legacy = serialize(component);

        // Shaded Adventure Component is not Paper's Component — use Bungee legacy.
        if (sender instanceof Player player) {
            BaseComponent[] components = TextComponent.fromLegacyText(legacy);
            player.spigot().sendMessage(components);
            return;
        }

        sender.sendMessage(legacy);
    }
}
