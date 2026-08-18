package ir.naiolix.networkcore.common.payload;

import java.util.List;

public record PlayerPresenceHeartbeatPayload(
    PayloadKind kind,
    long timestamp,
    List<Entry> players
) {

    public PlayerPresenceHeartbeatPayload {
        players = players == null ? List.of() : List.copyOf(players);
    }

    public record Entry(
        String playerId,
        String playerName,
        String serverId
    ) {
    }
}
