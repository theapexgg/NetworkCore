package ir.naiolix.networkcore.configuration.settings;

import net.kyori.adventure.text.Component;

import java.util.Objects;

public record ThemeSettings(Component prefix) {

    public ThemeSettings {
        Objects.requireNonNull(prefix, "prefix");
    }
}
