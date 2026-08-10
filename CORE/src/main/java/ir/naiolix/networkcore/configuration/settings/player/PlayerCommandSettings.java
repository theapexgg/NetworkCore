package ir.naiolix.networkcore.configuration.settings.player;

import java.util.List;

public record PlayerCommandSettings(
    List<String> hubAliases,
    List<String> lobbyAliases,
    List<String> serverAliases,
    List<String> findAliases,
    List<String> seenAliases,
    List<String> pingAliases,
    String hubPermission,
    String lobbyPermission,
    String serverPermission,
    String findPermission,
    String seenPermission,
    String pingPermission
) {
}
