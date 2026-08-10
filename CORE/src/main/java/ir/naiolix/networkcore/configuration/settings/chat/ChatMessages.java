package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.Objects;

public record ChatMessages(
    String onlyPlayer,
    String noPermission,
    String invalidArgument,
    String playerNotFound,
    String commandDisabled,
    String error,
    String emptyMessage,
    String muted,
    String swearBlocked,
    String rateLimited,
    String chatLocked,
    String chatLockEnabled,
    String chatLockDisabled,
    String chatCleared,
    String slowChatSet,
    String slowChatDisabled,
    String slowChatWait,
    String chatSpyEnabled,
    String chatSpyDisabled,
    String helpClearChat,
    String helpChatLock,
    String helpSlowChat,
    String helpChatSpy
) {

    public ChatMessages {
        Objects.requireNonNull(onlyPlayer, "onlyPlayer");
        Objects.requireNonNull(noPermission, "noPermission");
        Objects.requireNonNull(invalidArgument, "invalidArgument");
        Objects.requireNonNull(commandDisabled, "commandDisabled");
        Objects.requireNonNull(error, "error");
    }
}
