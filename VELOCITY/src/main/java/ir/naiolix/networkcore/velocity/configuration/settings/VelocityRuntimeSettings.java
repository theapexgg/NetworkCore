package ir.naiolix.networkcore.velocity.configuration.settings;

import java.time.Duration;

public record VelocityRuntimeSettings(
    int workerThreads,
    int workerQueueCapacity,
    int schedulerThreads,
    Duration shutdownTimeout
) {

    public VelocityRuntimeSettings {
        if (workerThreads <= 0 || workerQueueCapacity <= 0 || schedulerThreads <= 0) {
            throw new IllegalArgumentException("Velocity runtime settings must be positive.");
        }
    }
}
