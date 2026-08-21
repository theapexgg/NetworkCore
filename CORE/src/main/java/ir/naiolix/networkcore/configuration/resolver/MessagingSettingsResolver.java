package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.MessagingFile;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingCommandSettings;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingMessages;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.configuration.settings.messaging.PrivateMessageSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class MessagingSettingsResolver {

    public MessagingSettings resolve() {
        MessagingCommandSettings commands = new MessagingCommandSettings(
            list(MessagingFile.COMMANDS.MSG_ALIASES),
            list(MessagingFile.COMMANDS.REPLY_ALIASES),
            list(MessagingFile.COMMANDS.IGNORE_ALIASES),
            list(MessagingFile.COMMANDS.IGNORELIST_ALIASES),
            MessagingFile.COMMANDS.MSG_PERMISSION,
            MessagingFile.COMMANDS.REPLY_PERMISSION,
            MessagingFile.COMMANDS.IGNORE_PERMISSION,
            MessagingFile.COMMANDS.IGNORELIST_PERMISSION
        );
        PrivateMessageSettings privateMessages = new PrivateMessageSettings(
            Duration.ofMillis(MessagingFile.PRIVATE_MESSAGES.RATE_LIMIT_MS),
            MessagingFile.PRIVATE_MESSAGES.MAX_MESSAGE_LENGTH,
            MessagingFile.PRIVATE_MESSAGES.BLOCK_SELF_MESSAGE
        );

        return new MessagingSettings(commands, privateMessages, messages());
    }

    private MessagingMessages messages() {
        return new MessagingMessages(
            MessagingFile.MESSAGES.ONLY_PLAYER,
            MessagingFile.MESSAGES.NO_PERMISSION,
            MessagingFile.MESSAGES.INVALID_ARGUMENT,
            MessagingFile.MESSAGES.PLAYER_NOT_FOUND,
            MessagingFile.MESSAGES.ERROR,
            MessagingFile.MESSAGES.EMPTY_MESSAGE,
            MessagingFile.MESSAGES.SELF_MESSAGE,
            MessagingFile.MESSAGES.RATE_LIMITED,
            MessagingFile.MESSAGES.MUTED,
            MessagingFile.MESSAGES.TARGET_IGNORING,
            MessagingFile.MESSAGES.TARGET_VANISHED,
            MessagingFile.MESSAGES.NO_REPLY_TARGET,
            MessagingFile.MESSAGES.REPLY_TARGET_OFFLINE,
            MessagingFile.MESSAGES.IGNORE_ADDED,
            MessagingFile.MESSAGES.IGNORE_REMOVED,
            MessagingFile.MESSAGES.IGNORE_EMPTY,
            MessagingFile.MESSAGES.IGNORE_LIST_HEADER,
            MessagingFile.MESSAGES.PRIVATE_SENT,
            MessagingFile.MESSAGES.PRIVATE_RECEIVED,
            MessagingFile.MESSAGES.HELP_MSG,
            MessagingFile.MESSAGES.HELP_REPLY,
            MessagingFile.MESSAGES.HELP_IGNORE,
            MessagingFile.MESSAGES.HELP_IGNORELIST
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
