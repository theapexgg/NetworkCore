package ir.naiolix.networkcore.core.cores.friends.message;

import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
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

public final class FriendMessageService {

    private final ConfigurationManager configuration;
    private final MiniMessage miniMessage;

    public FriendMessageService(ConfigurationManager configuration) {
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

    public void sendRequestNotification(Player player, String requesterName) {
        String safeName = requesterName == null ? "Unknown" : requesterName;
        List<BaseComponent> components = new ArrayList<>();
        components.addAll(Arrays.asList(TextComponent.fromLegacyText(
            LegacyText.serialize(this.configuration.globalSettings().theme().prefix()) + " "
        )));
        components.addAll(Arrays.asList(TextComponent.fromLegacyText(
            ChatColor.YELLOW + safeName + ChatColor.GRAY + " sent you a friend request. "
        )));

        BaseComponent[] hover = new ComponentBuilder("Click to accept ")
            .color(ChatColor.GRAY)
            .append(safeName)
            .color(ChatColor.YELLOW)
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
