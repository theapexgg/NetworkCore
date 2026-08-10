package ir.naiolix.networkcore.core.cores.staff.message;

import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.function.Supplier;

public final class StaffMessageRenderer {

    private final Supplier<StaffSettings> settings;
    private final MiniMessage miniMessage;

    public StaffMessageRenderer(Supplier<StaffSettings> settings) {
        this.settings = settings;
        this.miniMessage = MiniMessage.miniMessage();
    }

    public Component render(
        StaffChannel channel,
        String sourceServer,
        String senderName,
        String prefix,
        String suffix,
        String message
    ) {
        String template = switch (channel) {
            case STAFF -> this.settings.get().channels().staffChatFormat();
            case ADMIN -> this.settings.get().channels().adminChatFormat();
            case HELPOP -> this.settings.get().channels().helpopFormat();
        };
        String formatted = apply(template, Map.of(
            "server",
            safe(sourceServer),
            "sender",
            safe(senderName),
            "prefix",
            safeMeta(prefix),
            "suffix",
            safeMeta(suffix),
            "message",
            safe(message)
        ));

        return this.miniMessage.deserialize(formatted);
    }

    public Component simple(String template) {
        return this.miniMessage.deserialize(template);
    }

    public Component simple(String template, Map<String, String> replacements) {
        return this.miniMessage.deserialize(apply(template, replacements));
    }

    public String safe(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized
            .replace("\\", "\\\\")
            .replace("<", "\\<");
    }

    private String safeMeta(String value) {
        return LegacyColorMapper.toMiniMessage(value);
    }

    private String apply(String template, Map<String, String> replacements) {
        String result = template;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        return result;
    }
}
