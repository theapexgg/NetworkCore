package ir.naiolix.networkcore.velocity.configuration.settings;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record VelocityPlayerSettings(
    Set<String> hiddenServers,
    Map<String, String> serverDisplayNames,
    String hiddenBypassPermission,
    String staffTransferAlertPermission,
    List<String> staffTransferReceivePermissions,
    Duration heartbeatInterval
) {

    public VelocityPlayerSettings {
        hiddenServers = Set.copyOf(hiddenServers);
        serverDisplayNames = Map.copyOf(serverDisplayNames);
        staffTransferReceivePermissions = List.copyOf(staffTransferReceivePermissions);
    }
}
