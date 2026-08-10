package ir.naiolix.networkcore.configuration.settings.mod;

import java.util.List;

public record ModItemSettings(
    int freezeSlot,
    String freezeMaterial,
    String freezeName,
    List<String> freezeLore,
    int inspectSlot,
    String inspectMaterial,
    String inspectName,
    List<String> inspectLore,
    int exitSlot,
    String exitMaterial,
    String exitName,
    List<String> exitLore
) {
}
