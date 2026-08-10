package ir.naiolix.networkcore.libraries.command.suggestion;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class Suggests {

    private static final Suggests EMPTY = new Suggests(Map.of());

    private final Map<Integer, List<String>> values;

    Suggests(Map<Integer, List<String>> values) {
        this.values = Map.copyOf(values);
    }

    public static Suggests empty() {
        return EMPTY;
    }

    public List<String> at(int argumentIndex, String input) {
        List<String> suggestions = this.values.get(argumentIndex);

        if (suggestions == null || suggestions.isEmpty()) {
            return Collections.emptyList();
        }

        String normalized = input == null ? "" : input.toLowerCase();

        return suggestions.stream()
            .filter(value -> value.toLowerCase().startsWith(normalized))
            .toList();
    }
}
