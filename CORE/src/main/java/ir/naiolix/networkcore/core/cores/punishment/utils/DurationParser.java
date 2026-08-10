package ir.naiolix.networkcore.core.cores.punishment.utils;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {

    private static final Pattern PART = Pattern.compile("(\\d+)(ms|s|m|h|d|w|mo|y)");

    private DurationParser() {
    }

    public static Optional<Duration> parse(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }

        String value = input.trim().toLowerCase(Locale.ROOT);

        if (value.equals("permanent") || value.equals("perm")) {
            return Optional.of(Duration.ZERO);
        }

        Matcher matcher = PART.matcher(value);
        Duration result = Duration.ZERO;
        int end = 0;

        while (matcher.find()) {
            if (matcher.start() != end) {
                return Optional.empty();
            }

            long amount = Long.parseLong(matcher.group(1));
            result = result.plus(toDuration(amount, matcher.group(2)));
            end = matcher.end();
        }

        if (end != value.length() || result.isNegative() || result.isZero()) {
            return Optional.empty();
        }

        return Optional.of(result);
    }

    public static boolean permanent(String input) {
        if (input == null) {
            return false;
        }

        String value = input.trim().toLowerCase(Locale.ROOT);
        return value.equals("permanent") || value.equals("perm");
    }

    private static Duration toDuration(long amount, String unit) {
        return switch (unit) {
            case "ms" -> Duration.ofMillis(amount);
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            case "h" -> Duration.ofHours(amount);
            case "d" -> Duration.ofDays(amount);
            case "w" -> Duration.ofDays(amount * 7L);
            case "mo" -> Duration.ofDays(amount * 30L);
            case "y" -> Duration.ofDays(amount * 365L);
            default -> throw new IllegalArgumentException("Unsupported duration unit " + unit);
        };
    }
}
