package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.Objects;

public record ChatFormatSettings(
    String publicChat,
    String spyChat,
    String mention
) {

    public ChatFormatSettings {
        Objects.requireNonNull(publicChat, "publicChat");
        Objects.requireNonNull(spyChat, "spyChat");
        Objects.requireNonNull(mention, "mention");
    }
}
