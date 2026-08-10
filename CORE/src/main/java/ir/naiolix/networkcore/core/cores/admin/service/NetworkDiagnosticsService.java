package ir.naiolix.networkcore.core.cores.admin.service;

import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.server.NetworkServerSnapshot;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class NetworkDiagnosticsService {

    private final NetworkService network;

    public NetworkDiagnosticsService(NetworkService network) {
        this.network = network;
    }

    public List<String> diagnostics() {
        Collection<NetworkServerSnapshot> servers = PlayerCore.getInstance().servers().servers();
        Collection<NetworkPlayerSnapshot> players = PlayerCore.getInstance()
            .players()
            .onlinePlayers();
        long staleServers = servers.stream()
            .filter(server -> heartbeatSeconds(server) > 30L)
            .count();
        List<String> lines = new ArrayList<>();

        lines.add("<gray>Runtime diagnostics:</gray>");
        lines.add("<dark_gray>•</dark_gray> <gray>Local node:</gray> <yellow>"
            + safe(this.network.localServer().displayName()) + "</yellow> <dark_gray>(</dark_gray>"
            + "<white>" + safe(this.network.localServer().nodeId()) + "</white>"
            + "<dark_gray>)</dark_gray>");
        lines.add("<dark_gray>•</dark_gray> <gray>Redis transport:</gray> "
            + transportState());
        lines.add("<dark_gray>•</dark_gray> <gray>Known servers:</gray> <yellow>"
            + servers.size() + "</yellow>");
        lines.add("<dark_gray>•</dark_gray> <gray>Cached players:</gray> <yellow>"
            + players.size() + "</yellow>");
        lines.add("<dark_gray>•</dark_gray> <gray>Stale heartbeats:</gray> <yellow>"
            + staleServers + "</yellow>");
        return lines;
    }

    public List<String> playerLines() {
        Collection<NetworkPlayerSnapshot> players = PlayerCore.getInstance()
            .players()
            .onlinePlayers();
        List<String> lines = new ArrayList<>();

        if (players.isEmpty()) {
            lines.add("<red>No online players are cached yet.</red>");
            return lines;
        }

        lines.add("<gray>Cached online players:</gray>");
        players.stream()
            .sorted((first, second) -> VisibilityNames.visibleName(
                first.uniqueId(),
                first.name()
            ).compareToIgnoreCase(VisibilityNames.visibleName(
                second.uniqueId(),
                second.name()
            )))
            .map(this::playerLine)
            .forEach(lines::add);
        return lines;
    }

    private String playerLine(NetworkPlayerSnapshot player) {
        return "<dark_gray>•</dark_gray> <yellow>" + safe(VisibilityNames.visibleName(
            player.uniqueId(),
            player.name()
        )) + "</yellow> "
            + "<dark_gray>│</dark_gray> <gray>"
            + safe(PlayerCore.getInstance().servers().displayName(player.serverId())) + "</gray>";
    }

    private long heartbeatSeconds(NetworkServerSnapshot server) {
        Instant heartbeat = server.lastHeartbeat();

        if (heartbeat == null) {
            return -1L;
        }

        return Math.max(0L, Duration.between(heartbeat, Instant.now()).toSeconds());
    }

    private String transportState() {
        if (this.network.transportReady()) {
            return "<green>ready</green>";
        }

        return "<red>not ready</red>";
    }

    private String safe(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }
}
