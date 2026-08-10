package ir.naiolix.networkcore.configuration.settings;

import java.time.Duration;

public record MongoSettings(
    String uri,
    String database,
    int minPoolSize,
    int maxPoolSize,
    Duration connectTimeout,
    Duration serverSelectionTimeout,
    Duration healthInterval
) {

    public MongoSettings {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("MongoDB URI cannot be blank.");
        }

        if (database == null || database.isBlank()) {
            throw new IllegalArgumentException("MongoDB database cannot be blank.");
        }

        if (minPoolSize < 0 || maxPoolSize <= 0 || minPoolSize > maxPoolSize) {
            throw new IllegalArgumentException("MongoDB pool sizes are invalid.");
        }

        if (!isPositive(connectTimeout)
            || !isPositive(serverSelectionTimeout)
            || !isPositive(healthInterval)) {
            throw new IllegalArgumentException("MongoDB durations must be positive.");
        }
    }

    private static boolean isPositive(Duration duration) {
        return duration != null && !duration.isZero() && !duration.isNegative();
    }
}
