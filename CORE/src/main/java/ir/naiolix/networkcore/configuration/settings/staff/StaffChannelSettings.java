package ir.naiolix.networkcore.configuration.settings.staff;

import java.time.Duration;

public record StaffChannelSettings(
    Duration staffChatRateLimit,
    Duration adminChatRateLimit,
    Duration helpopRateLimit,
    int maxMessageLength,
    String staffChatFormat,
    String adminChatFormat,
    String helpopFormat,
    String staffTransferFormat
) {
}
