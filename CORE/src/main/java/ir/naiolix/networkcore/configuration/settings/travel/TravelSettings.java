package ir.naiolix.networkcore.configuration.settings.travel;

import java.util.Objects;

public record TravelSettings(
    TravelCommandSettings commands,
    TravelPolicySettings policy,
    TravelGuiSettings gui,
    TravelMessages messages
) {

    public TravelSettings {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(gui, "gui");
        Objects.requireNonNull(messages, "messages");
    }
}
