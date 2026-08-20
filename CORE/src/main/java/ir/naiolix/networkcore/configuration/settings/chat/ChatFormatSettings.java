package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record ChatFormatSettings(
    String publicChat,
    String spyChat,
    String mention,
    Map<String, String> tagDisplays
) {

    public ChatFormatSettings {
        Objects.requireNonNull(publicChat, "publicChat");
        Objects.requireNonNull(spyChat, "spyChat");
        Objects.requireNonNull(mention, "mention");
        Objects.requireNonNull(tagDisplays, "tagDisplays");
        tagDisplays = Map.copyOf(tagDisplays);
    }

    public String tagDisplay(String tagId) {
        if (tagId == null || tagId.isBlank()) {
            return "";
        }

        String key = tagId.toLowerCase(Locale.ROOT);

        if (key.equals("default") || key.equals("player")) {
            return "";
        }

        String display = tagDisplays.get(key);

        if (display == null) {
            display = tagDisplays.get(tagId);
        }

        return display == null ? "" : display;
    }
}
