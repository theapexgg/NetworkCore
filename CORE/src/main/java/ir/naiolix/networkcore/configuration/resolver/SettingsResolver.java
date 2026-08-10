package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.SettingsFile;
import ir.naiolix.networkcore.configuration.settings.ExecutorSettings;
import ir.naiolix.networkcore.configuration.settings.FrequencySettings;
import ir.naiolix.networkcore.configuration.settings.GlobalSettings;
import ir.naiolix.networkcore.configuration.settings.MongoSettings;
import ir.naiolix.networkcore.configuration.settings.RedisSettings;
import ir.naiolix.networkcore.configuration.settings.ThemeSettings;

import java.time.Duration;

public final class SettingsResolver {

    private final ComponentResolver componentResolver;

    public SettingsResolver(ComponentResolver componentResolver) {
        this.componentResolver = componentResolver;
    }

    public GlobalSettings resolve() {
        MongoSettings mongo = new MongoSettings(
            SettingsFile.MONGODB.URI,
            SettingsFile.MONGODB.DATABASE,
            SettingsFile.MONGODB.MIN_POOL_SIZE,
            SettingsFile.MONGODB.MAX_POOL_SIZE,
            Duration.ofMillis(SettingsFile.MONGODB.CONNECT_TIMEOUT_MS),
            Duration.ofMillis(SettingsFile.MONGODB.SERVER_SELECTION_TIMEOUT_MS),
            Duration.ofMillis(SettingsFile.MONGODB.HEALTH_INTERVAL_MS)
        );

        RedisSettings redis = new RedisSettings(SettingsFile.REDIS.URI);
        ExecutorSettings executor = new ExecutorSettings(
            SettingsFile.RUNTIME.WORKER_THREADS,
            SettingsFile.RUNTIME.WORKER_QUEUE_CAPACITY,
            SettingsFile.RUNTIME.SCHEDULER_THREADS,
            Duration.ofMillis(SettingsFile.RUNTIME.SHUTDOWN_TIMEOUT_MS)
        );
        FrequencySettings frequency = new FrequencySettings(
            Duration.ofMillis(SettingsFile.FREQUENCY.DEFAULT_INTERVAL_MS),
            SettingsFile.FREQUENCY.BYPASS_PERMISSION
        );
        ThemeSettings theme = new ThemeSettings(
            this.componentResolver.resolve(SettingsFile.THEME.PREFIX)
        );

        return new GlobalSettings(mongo, redis, executor, frequency, theme);
    }
}
