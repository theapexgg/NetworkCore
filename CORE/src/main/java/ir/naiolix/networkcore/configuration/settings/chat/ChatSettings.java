package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.Objects;

public record ChatSettings(
    ChatCommandSettings commands,
    ChatPolicySettings policy,
    ChatFormatSettings format,
    ChatMessages messages
) {

    public ChatSettings {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(messages, "messages");
    }
}
