package ir.naiolix.networkcore.core.cores.chat.service;

import ir.naiolix.networkcore.common.payload.ChatMessagePayload;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.message.ProfileLevelColor;
import ir.naiolix.networkcore.util.text.PlaceholderBridge;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ChatFormatService {

    private final Supplier<ChatSettings> settings;
    private final ChatMessageService messages;

    public ChatFormatService(Supplier<ChatSettings> settings, ChatMessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public Component publicMessage(ChatMessagePayload payload, Player viewer) {
        String message = payload.message();

        if (this.settings.get().policy().mentionHighlight()) {
            message = highlightMention(
                message,
                VisibilityNames.visibleName(viewer.getUniqueId(), viewer.getName())
            );
        } else {
            message = this.messages.safe(message);
        }

        String format = PlaceholderBridge.apply(viewer, this.settings.get().format().publicChat());
        return this.messages.render(format, Map.of(
            "server",
            this.messages.safe(payload.sourceServerId()),
            "level",
            ProfileLevelColor.tagged(payload.profileLevel()),
            "player",
            this.messages.safe(payload.senderName()),
            "prefix",
            ensureTrailingSpace(this.messages.safeMeta(payload.prefix())),
            "suffix",
            this.messages.safeMeta(payload.suffix()),
            "message",
            coloredMessage(payload.chatColor(), message)
        ));
    }

    public Component spyMessage(ChatMessagePayload payload) {
        String format = this.settings.get().format().spyChat();
        return this.messages.render(format, Map.of(
            "server",
            this.messages.safe(payload.sourceServerId()),
            "level",
            ProfileLevelColor.tagged(payload.profileLevel()),
            "player",
            this.messages.safe(payload.senderName()),
            "uuid",
            this.messages.safe(payload.senderId()),
            "message",
            coloredMessage(payload.chatColor(), this.messages.safe(payload.message()))
        ));
    }

    private String coloredMessage(String chatColor, String message) {
        String color = chatColor == null || chatColor.isBlank() ? "&f" : chatColor;
        return this.messages.safeMeta(color) + message;
    }

    private String ensureTrailingSpace(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        return prefix.endsWith(" ") ? prefix : prefix + " ";
    }

    public boolean mentions(ChatMessagePayload payload, Player viewer) {
        String message = payload.message().toLowerCase(Locale.ROOT);
        String name = VisibilityNames.visibleName(viewer.getUniqueId(), viewer.getName())
            .toLowerCase(Locale.ROOT);

        return message.contains(name);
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
