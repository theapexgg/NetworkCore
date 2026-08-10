package ir.naiolix.networkcore.configuration.settings;

import java.time.Duration;

public record FrequencySettings(Duration defaultInterval, String bypassPermission) {

    public FrequencySettings {
        if (defaultInterval == null || defaultInterval.isNegative()) {
            throw new IllegalArgumentException("Frequency interval cannot be negative.");
        }

        if (bypassPermission == null) {
            throw new IllegalArgumentException("Frequency bypass permission cannot be null.");
        }
    }
}
