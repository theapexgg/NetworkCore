package ir.naiolix.networkcore.core.cores.punishment.service;

import java.time.Duration;
import java.time.Instant;

public final class DurationFormatter {

    private DurationFormatter() {
    }

    public static String describe(Instant expiresAt) {
        if (expiresAt == null) {
            return "permanent";
        }

        Duration duration = Duration.between(Instant.now(), expiresAt);

        if (duration.isNegative() || duration.isZero()) {
            return "expired";
        }

        long days = duration.toDays();

        if (days > 0L) {
            return days + "d";
        }

        long hours = duration.toHours();

        if (hours > 0L) {
            return hours + "h";
        }

        long minutes = duration.toMinutes();

        if (minutes > 0L) {
            return minutes + "m";
        }

        return duration.toSeconds() + "s";
    }
}
