package ir.naiolix.networkcore.configuration.settings.punishment;

import java.util.List;

public record PunishmentReasonSettings(
    List<String> entries
) {

    public PunishmentReasonSettings {
        entries = List.copyOf(entries);
    }
}
