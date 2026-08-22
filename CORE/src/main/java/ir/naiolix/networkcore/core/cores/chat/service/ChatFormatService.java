package ir.naiolix.networkcore.core.cores.chat.service;

import ir.naiolix.networkcore.common.payload.ChatMessagePayload;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.message.LegacyColorMapper;
import ir.naiolix.networkcore.core.cores.chat.message.ProfileLevelColor;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class ChatFormatService {

    private final Supplier<ChatSettings> settings;
    private final ChatMessageService messages;

    public ChatFormatService(Supplier<ChatSettings> settings, ChatMessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public Component publicMessage(ChatMessagePayload payload, Player viewer) {
        String body = payload.message();

        if (this.settings.get().policy().mentionHighlight()) {
            body = highlightMention(
                body,
                VisibilityNames.visibleName(viewer.getUniqueId(), viewer.getName())
            );
        } else {
            body = this.messages.safe(body);
        }

        // Chat-color UIs often inject raw & codes (e.g. &f&l). Convert them here.
        body = LegacyColorMapper.toMiniMessage(body);
        String message = coloredMessage(payload.chatColor(), body);
        String tag = resolveTag(payload.tag());
        String player = coloredPlayer(payload.prefix(), payload.senderName());

        Map<String, String> replacements = new HashMap<>();
        replacements.put("server", this.messages.safe(payload.sourceServerId()));
        replacements.put("player", player);
        replacements.put("prefix", spacedMeta(payload.prefix()));
        replacements.put("suffix", this.messages.safeMeta(payload.suffix()));
        replacements.put("message", message);
        replacements.put("level", ProfileLevelColor.tagged(safeLevel(payload.profileLevel())));
        replacements.put("tag", tag);
        replacements.put("clantag", resolveClanTag(payload));

        String format = applyTokens(this.settings.get().format().publicChat(), replacements);
        format = PlaceholderBridge.apply(viewer, format);
        return this.messages.render(format, Map.of());
    }

    public Component spyMessage(ChatMessagePayload payload) {
        String format = this.settings.get().format().spyChat();
        return this.messages.render(format, Map.of(
            "server",
            this.messages.safe(payload.sourceServerId()),
            "player",
            this.messages.safe(payload.senderName()),
            "uuid",
            this.messages.safe(payload.senderId()),
            "message",
            this.messages.safe(payload.message())
        ));
    }

    public boolean mentions(ChatMessagePayload payload, Player viewer) {
        String message = payload.message().toLowerCase(Locale.ROOT);
        String name = VisibilityNames.visibleName(viewer.getUniqueId(), viewer.getName())
            .toLowerCase(Locale.ROOT);

        return message.contains(name);
    }

    private String applyTokens(String template, Map<String, String> replacements) {
        String result = template == null ? "" : template;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            String value = entry.getValue() == null ? "" : entry.getValue();
            result = result.replace("{" + entry.getKey() + "}", value);
        }

        return result;
    }

    private String spacedMeta(String value) {
        String rendered = this.messages.safeMeta(value);

        if (rendered.isBlank()) {
            return "";
        }

        return rendered.endsWith(" ") ? rendered : rendered + " ";
    }

    private String resolveTag(String tagId) {
        String display = this.settings.get().format().tagDisplay(tagId);

        if (display == null || display.isBlank()) {
            return "";
        }

        String rendered = this.messages.safeMeta(display.trim());

        if (rendered.isBlank()) {
            return "";
        }

        return rendered.endsWith(" ") ? rendered : rendered + " ";
    }

    /**
     * Apex Teams clan tag between level and rank. Empty on Hub / players with no team.
     */
    private String resolveClanTag(ChatMessagePayload payload) {
        if (payload == null || payload.senderId() == null || payload.senderId().isBlank()) {
            return "";
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("ApexCore")) {
            return "";
        }
        try {
            Player sender = Bukkit.getPlayer(UUID.fromString(payload.senderId()));
            if (sender == null || !sender.isOnline()) {
                return "";
            }
            String rendered = PlaceholderBridge.apply(sender, "%apex_clan_chat%");
            if (rendered == null || rendered.isBlank() || rendered.contains("%apex_clan_chat%")) {
                return "";
            }
            return this.messages.safeMeta(rendered);
        } catch (Exception ignored) {
            return "";
        }
    }

    private String coloredPlayer(String prefix, String senderName) {
        String name = this.messages.safe(senderName);
        return LegacyColorMapper.wrap(trailingColorOnly(prefix), name);
    }

    private String coloredMessage(String chatColor, String safeBody) {
        return LegacyColorMapper.wrap(chatColor, safeBody);
    }

    private String trailingColorOnly(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "&7";
        }

        String translated = ChatColor.translateAlternateColorCodes('&', prefix);
        String lastColors = ChatColor.getLastColors(translated);

        if (lastColors == null || lastColors.isEmpty()) {
            return "&7";
        }

        return LegacyColorMapper.colorOnly(lastColors);
    }

    private int safeLevel(int profileLevel) {
        return profileLevel < 1 ? 1 : profileLevel;
    }

    private String highlightMention(String rawMessage, String playerName) {
        String safe = this.messages.safe(rawMessage);
        String lowerMessage = safe.toLowerCase(Locale.ROOT);
        String lowerName = playerName.toLowerCase(Locale.ROOT);
        int index = lowerMessage.indexOf(lowerName);

        if (index < 0) {
            return safe;
        }

        String before = safe.substring(0, index);
        String match = safe.substring(index, index + playerName.length());
        String after = safe.substring(index + playerName.length());
        String highlighted = this.settings.get().format().mention()
            .replace("{player}", this.messages.safe(match));

        return before + highlighted + after;
    }
}
