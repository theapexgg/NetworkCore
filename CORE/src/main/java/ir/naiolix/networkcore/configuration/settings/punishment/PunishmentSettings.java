package ir.naiolix.networkcore.configuration.settings.punishment;

import java.util.Objects;

public record PunishmentSettings(
    PunishmentCommandSettings commands,
    PunishmentPolicySettings policy,
    PunishmentMessages messages,
    PunishmentReasonSettings reasons,
    PunishmentGuiSettings gui
) {

    public PunishmentSettings {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(reasons, "reasons");
        Objects.requireNonNull(gui, "gui");
    }
}
