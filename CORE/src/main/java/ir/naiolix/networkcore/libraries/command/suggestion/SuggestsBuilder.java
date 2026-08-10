package ir.naiolix.networkcore.libraries.command.suggestion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SuggestsBuilder {

    private final Map<Integer, List<String>> values;

    private SuggestsBuilder() {
        this.values = new LinkedHashMap<>();
    }

    public static SuggestsBuilder builder() {
        return new SuggestsBuilder();
    }

    public SuggestsBuilder addSuggest(int argumentIndex, String suggestion) {
        this.values.computeIfAbsent(argumentIndex, ignored -> new ArrayList<>())
            .add(suggestion);
        return this;
    }

    public SuggestsBuilder addSuggests(int argumentIndex, Iterable<String> suggestions) {
        for (String suggestion : suggestions) {
            addSuggest(argumentIndex, suggestion);
        }

        return this;
    }

    public Suggests build() {
        Map<Integer, List<String>> immutable = new LinkedHashMap<>();
        this.values.forEach((key, value) -> immutable.put(key, List.copyOf(value)));
        return new Suggests(immutable);
    }
}
