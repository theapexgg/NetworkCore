package ir.naiolix.networkcore.api.player;

/**
 * Network-wide profile progression derived from {@code profileXp}.
 */
public record ProfileProgression(
    int profileXp,
    int profileLevel,
    int profileXpIntoLevel,
    int profileXpForNextLevel
) {

    public ProfileProgression {
        if (profileXp < 0) {
            throw new IllegalArgumentException("profileXp cannot be negative");
        }
        if (profileLevel < 1) {
            throw new IllegalArgumentException("profileLevel must be at least 1");
        }
        if (profileXpIntoLevel < 0) {
            throw new IllegalArgumentException("profileXpIntoLevel cannot be negative");
        }
        if (profileXpForNextLevel < 1) {
            throw new IllegalArgumentException("profileXpForNextLevel must be positive");
        }
    }

    public int prestigeSteps() {
        return profileLevel / 100;
    }
}
