package ir.naiolix.networkcore.configuration.settings.utility;

import java.util.Objects;

public record UtilitySettings(
    UtilityCommandSettings commands,
    UtilityPolicySettings policy,
    UtilityMessages messages
) {

    public UtilitySettings {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(messages, "messages");
    }
}
