package ir.naiolix.networkcore.configuration.settings.player;

public record PlayerProgressionSettings(
    int xpPerLevelEarly,
    int xpPerLevelMid,
    int xpPerLevelLate,
    int xpPerLevelLateGrowthEvery,
    int xpPerLevelLateGrowthAmount,
    int xpPerLevelCenturyBonus,
    double scaleAt100Plus,
    boolean passiveDisabledAt100Plus,
    String apexImportDatabase
) {

    public PlayerProgressionSettings {
        if (xpPerLevelEarly < 100) {
            throw new IllegalArgumentException("xpPerLevelEarly must be >= 100");
        }
        if (xpPerLevelMid < xpPerLevelEarly) {
            throw new IllegalArgumentException("xpPerLevelMid must be >= early");
        }
        if (xpPerLevelLate < xpPerLevelMid) {
            throw new IllegalArgumentException("xpPerLevelLate must be >= mid");
        }
        if (xpPerLevelLateGrowthEvery < 1) {
            throw new IllegalArgumentException("xpPerLevelLateGrowthEvery must be >= 1");
        }
        if (scaleAt100Plus < 0.0D || scaleAt100Plus > 1.0D) {
            throw new IllegalArgumentException("scaleAt100Plus must be between 0 and 1");
        }
        if (apexImportDatabase == null || apexImportDatabase.isBlank()) {
            apexImportDatabase = "apexcore";
        }
    }
}
