package ir.naiolix.networkcore.configuration.settings.messaging;

import java.time.Duration;

public record PrivateMessageSettings(
    Duration rateLimit,
    int maxMessageLength,
    boolean blockSelfMessage
) {

    public PrivateMessageSettings {
        if (rateLimit == null || rateLimit.isNegative()) {
            throw new IllegalArgumentException("rate limit cannot be negative");
        }

        if (maxMessageLength < 1) {
            throw new IllegalArgumentException("max message length must be positive");
        }
    }
}
