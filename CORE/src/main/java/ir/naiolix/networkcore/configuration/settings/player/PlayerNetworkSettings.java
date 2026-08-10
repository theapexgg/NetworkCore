package ir.naiolix.networkcore.configuration.settings.player;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

public record PlayerNetworkSettings(
    String hubServer,
    Set<String> knownServers,
    Map<String, String> serverDisplayNames,
    Set<String> hiddenServers,
    String hiddenBypassPermission,
    Duration heartbeatInterval,
    Duration staleServerAfter,
    Duration playerCacheTtl
) {

    public PlayerNetworkSettings {
        if (hubServer == null || hubServer.isBlank()) {
            throw new IllegalArgumentException("hubServer cannot be blank");
        }

        knownServers = Set.copyOf(knownServers);
        serverDisplayNames = Map.copyOf(serverDisplayNames);
        hiddenServers = Set.copyOf(hiddenServers);
    }
}
