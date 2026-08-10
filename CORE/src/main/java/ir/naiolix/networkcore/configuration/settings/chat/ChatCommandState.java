package ir.naiolix.networkcore.configuration.settings.chat;

import java.util.List;
import java.util.Objects;

public record ChatCommandState(
    boolean enabled,
    List<String> aliases,
    String permission
) {

    public ChatCommandState {
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(permission, "permission");
    }
}
