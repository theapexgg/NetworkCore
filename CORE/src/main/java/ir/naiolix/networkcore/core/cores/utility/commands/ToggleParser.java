package ir.naiolix.networkcore.core.cores.utility.commands;

import java.util.Optional;

final class ToggleParser {

    Optional<Boolean> parse(String input) {
        if (input == null) {
            return Optional.empty();
        }

        return switch (input.toLowerCase()) {
            case "on", "enable", "enabled", "true", "yes" -> Optional.of(true);
            case "off", "disable", "disabled", "false", "no" -> Optional.of(false);
            default -> Optional.empty();
        };
    }
}
