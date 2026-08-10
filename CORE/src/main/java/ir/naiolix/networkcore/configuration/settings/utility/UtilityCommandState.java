package ir.naiolix.networkcore.configuration.settings.utility;

import java.util.List;
import java.util.Objects;

public record UtilityCommandState(
    boolean enabled,
    List<String> aliases,
    String permission
) {

    public UtilityCommandState {
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(permission, "permission");
    }
}
