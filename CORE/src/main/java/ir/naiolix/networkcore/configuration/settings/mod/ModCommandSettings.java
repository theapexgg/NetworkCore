package ir.naiolix.networkcore.configuration.settings.mod;

import java.util.List;

public record ModCommandSettings(
    List<String> modAliases,
    List<String> freezeAliases,
    List<String> unfreezeAliases,
    List<String> inspectAliases,
    String modPermission,
    String freezePermission,
    String inspectPermission
) {
}
