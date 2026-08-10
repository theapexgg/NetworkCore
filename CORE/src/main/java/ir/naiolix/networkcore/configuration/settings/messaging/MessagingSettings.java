package ir.naiolix.networkcore.configuration.settings.messaging;

public record MessagingSettings(
    MessagingCommandSettings commands,
    PrivateMessageSettings privateMessages,
    MessagingMessages messages
) {
}
