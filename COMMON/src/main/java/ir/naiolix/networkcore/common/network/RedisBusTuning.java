package ir.naiolix.networkcore.common.network;

import java.time.Duration;

public record RedisBusTuning(
    int outboundQueueCapacity,
    int deduplicationCapacity,
    Duration deduplicationTtl,
    Duration reconnectDelay
) {

    public RedisBusTuning {
        if (outboundQueueCapacity < 128) {
            throw new IllegalArgumentException("outboundQueueCapacity must be at least 128");
        }

        if (deduplicationCapacity < 1024) {
            throw new IllegalArgumentException("deduplicationCapacity must be at least 1024");
        }

        if (deduplicationTtl == null || deduplicationTtl.isNegative()) {
            throw new IllegalArgumentException("deduplicationTtl must be positive");
        }

        if (reconnectDelay == null || reconnectDelay.isNegative()) {
            throw new IllegalArgumentException("reconnectDelay must be positive");
        }
    }
}
