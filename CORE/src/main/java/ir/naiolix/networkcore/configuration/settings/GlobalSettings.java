package ir.naiolix.networkcore.configuration.settings;

import java.util.Objects;

public record GlobalSettings(
    MongoSettings mongo,
    RedisSettings redis,
    ExecutorSettings executor,
    FrequencySettings frequency,
    ThemeSettings theme
) {

    public GlobalSettings {
        Objects.requireNonNull(mongo, "mongo");
        Objects.requireNonNull(redis, "redis");
        Objects.requireNonNull(executor, "executor");
        Objects.requireNonNull(frequency, "frequency");
        Objects.requireNonNull(theme, "theme");
    }
}
