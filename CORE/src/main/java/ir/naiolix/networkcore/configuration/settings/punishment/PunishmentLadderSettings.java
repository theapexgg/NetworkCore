package ir.naiolix.networkcore.configuration.settings.punishment;

import java.util.List;

public record PunishmentLadderSettings(
    List<String> banLadders,
    List<String> muteLadders,
    List<String> banTemplates,
    List<String> muteTemplates
) {

    public PunishmentLadderSettings {
        banLadders = List.copyOf(banLadders);
        muteLadders = List.copyOf(muteLadders);
        banTemplates = List.copyOf(banTemplates);
        muteTemplates = List.copyOf(muteTemplates);
    }
}
