package ir.naiolix.networkcore.configuration.settings.travel;

import java.util.List;
import java.util.Objects;

public record TravelCommandState(
    boolean enabled,
    List<String> aliases,
    String permission
) {

    public TravelCommandState {
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(permission, "permission");
    }
}
