package ir.naiolix.networkcore.core.cores.player.model;

import ir.naiolix.networkcore.api.player.NetworkPlayerGlobals;

import java.time.Instant;
import java.util.UUID;

public record PlayerActivityRecord(
    UUID uniqueId,
    String name,
    String lastKnownServer,
    Instant lastLogin,
    Instant lastLogout,
    boolean online,
    int profileXp,
    int profileLevel,
    int profileXpIntoLevel,
    int profileXpForNextLevel,
    NetworkPlayerGlobals globals
) {
}
