package ir.naiolix.networkcore.core.cores.friends.message;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Friends lines are self-contained (Apex {@code FRIENDS »} channel style).
 * Do not prepend the global NetworkCore theme prefix.
 */
public final class FriendMessageService {

    private static final String CHANNEL =
        "<gold><bold>FRIENDS</bold></gold> <dark_gray>»</dark_gray> ";

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public void send(CommandSender sender, String template) {
        send(sender, template, Map.of());
    }

    public void send(CommandSender sender, String template, Map<String, String> replacements) {
        LegacyText.send(
            sender,
            this.miniMessage.deserialize(CHANNEL + apply(sender, template, replacements))
        );
    }

    public void sendBlank(CommandSender sender) {
        sender.sendMessage("");
    }

    public void sendHelpLine(
        CommandSender sender,
        String label,
        String usage,
        String fill,
        String description,
        boolean run
    ) {
        TextComponent command = new TextComponent("  /friends " + label);
        command.setColor(ChatColor.YELLOW);
        command.setHoverEvent(new HoverEvent(
            HoverEvent.Action.SHOW_TEXT,
            new ComponentBuilder(usage)
                .color(ChatColor.YELLOW)
                .append("\n")
                .append(description)
                .color(ChatColor.GRAY)
                .create()
        ));
        command.setClickEvent(new ClickEvent(
            run ? ClickEvent.Action.RUN_COMMAND : ClickEvent.Action.SUGGEST_COMMAND,
            fill
        ));

        TextComponent line = new TextComponent("");
        line.addExtra(command);
        line.addExtra(new TextComponent(ChatColor.DARK_GRAY + " » " + ChatColor.GRAY + description));

        if (sender instanceof Player player) {
            player.spigot().sendMessage(line);
            return;
        }

        sender.sendMessage(line.toLegacyText());
    }

    public void sendRequestNotification(Player player, String requesterName) {
        String safeName = requesterName == null || requesterName.isBlank() ? "Unknown" : requesterName;
        List<BaseComponent> components = new ArrayList<>();
        components.addAll(Arrays.asList(TextComponent.fromLegacyText(
            LegacyText.miniMessage(CHANNEL)
        )));
        components.addAll(Arrays.asList(TextComponent.fromLegacyText(
            ChatColor.WHITE + safeName + ChatColor.GRAY + " sent you a friend request. "
        )));

        BaseComponent[] hover = new ComponentBuilder("Click to accept ")
            .color(ChatColor.GRAY)
            .append(safeName)
            .color(ChatColor.WHITE)
            .create();
        BaseComponent[] accept = new ComponentBuilder("[ACCEPT]")
            .color(ChatColor.GREEN)
            .bold(true)
            .event(new ClickEvent(
                ClickEvent.Action.RUN_COMMAND,
                "/friends accept " + safeName
            ))
            .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover))
            .create();
        components.addAll(Arrays.asList(accept));

        player.spigot().sendMessage(components.toArray(new BaseComponent[0]));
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
