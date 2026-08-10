package ir.naiolix.networkcore.core.cores.utility.commands;

import org.bukkit.GameMode;

import java.util.Locale;
import java.util.Optional;

final class GameModeParser {

    Optional<GameMode> parse(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }

        return switch (input.toLowerCase(Locale.ROOT)) {
            case "0", "s", "survival" -> Optional.of(GameMode.SURVIVAL);
            case "1", "c", "creative" -> Optional.of(GameMode.CREATIVE);
            case "2", "a", "adventure" -> Optional.of(GameMode.ADVENTURE);
            case "3", "sp", "spectator" -> Optional.of(GameMode.SPECTATOR);
            default -> Optional.empty();
        };
    }
}
