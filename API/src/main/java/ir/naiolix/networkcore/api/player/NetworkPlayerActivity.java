package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.UUID;

public record NetworkPlayerActivity(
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

    public NetworkPlayerActivity {
        if (uniqueId == null) {
            throw new IllegalArgumentException("uniqueId cannot be null");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }

        if (lastKnownServer == null) {
            throw new IllegalArgumentException("lastKnownServer cannot be null");
        }

        if (profileXp < 0) {
            throw new IllegalArgumentException("profileXp cannot be negative");
        }

        if (profileLevel < 1) {
            profileLevel = 1;
        }

        if (profileXpIntoLevel < 0) {
            profileXpIntoLevel = 0;
        }

        if (profileXpForNextLevel < 0) {
            profileXpForNextLevel = 0;
        }

        if (globals == null) {
            globals = NetworkPlayerGlobals.empty();
        }
    }

    public static NetworkPlayerActivity of(
        UUID uniqueId,
        String name,
        String lastKnownServer,
        Instant lastLogin,
        Instant lastLogout,
        boolean online,
        ProfileProgression progression,
        NetworkPlayerGlobals globals
    ) {
        ProfileProgression safe = progression == null
            ? new ProfileProgression(0, 1, 0, 1)
            : progression;
        return new NetworkPlayerActivity(
            uniqueId,
            name,
            lastKnownServer,
            lastLogin,
            lastLogout,
            online,
            safe.profileXp(),
            safe.profileLevel(),
            safe.profileXpIntoLevel(),
            safe.profileXpForNextLevel(),
            globals == null ? NetworkPlayerGlobals.empty() : globals
        );
    }

    public ProfileProgression progression() {
        return new ProfileProgression(
            this.profileXp,
            Math.max(1, this.profileLevel),
            Math.max(0, this.profileXpIntoLevel),
            Math.max(1, this.profileXpForNextLevel)
        );
    }
}
