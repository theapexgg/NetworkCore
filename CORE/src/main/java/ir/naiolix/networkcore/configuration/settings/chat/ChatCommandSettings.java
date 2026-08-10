package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.Objects;

public record ChatCommandSettings(
    ChatCommandState clearChat,
    ChatCommandState chatLock,
    ChatCommandState slowChat,
    ChatCommandState chatSpy
) {

    public ChatCommandSettings {
        Objects.requireNonNull(clearChat, "clearChat");
        Objects.requireNonNull(chatLock, "chatLock");
        Objects.requireNonNull(slowChat, "slowChat");
        Objects.requireNonNull(chatSpy, "chatSpy");
    }
}
