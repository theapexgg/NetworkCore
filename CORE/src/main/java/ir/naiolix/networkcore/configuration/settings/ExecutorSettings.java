package ir.naiolix.networkcore.configuration.settings;

import java.time.Duration;

public record ExecutorSettings(
    int workerThreads,
    int workerQueueCapacity,
    int schedulerThreads,
    Duration shutdownTimeout
) {

    public ExecutorSettings {
        if (workerThreads <= 0 || workerQueueCapacity <= 0 || schedulerThreads <= 0) {
            throw new IllegalArgumentException("Executor settings must be positive.");
        }

        if (shutdownTimeout == null || shutdownTimeout.isNegative()) {
            throw new IllegalArgumentException("Executor shutdown timeout cannot be negative.");
        }
    }
}
