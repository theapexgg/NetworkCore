package ir.naiolix.networkcore.configuration.settings.utility;

public record UtilityPolicySettings(
    double nearRadius,
    int topExtraY,
    boolean backCaptureTeleports,
    boolean backCaptureDeaths,
    boolean repairAllArmor,
    int maxSpeed,
    int defaultBurnSeconds,
    int maxGiveAmount,
    int maxExpLevelChange
) {

    public UtilityPolicySettings {
        if (nearRadius < 1.0D) {
            throw new IllegalArgumentException("nearRadius must be positive");
        }

        if (maxSpeed < 1) {
            throw new IllegalArgumentException("maxSpeed must be positive");
        }

        if (defaultBurnSeconds < 1) {
            throw new IllegalArgumentException("defaultBurnSeconds must be positive");
        }

        if (maxGiveAmount < 1) {
            throw new IllegalArgumentException("maxGiveAmount must be positive");
        }

        if (maxExpLevelChange < 1) {
            throw new IllegalArgumentException("maxExpLevelChange must be positive");
        }
    }
}
