package ir.naiolix.networkcore.configuration.settings;

import net.kyori.adventure.text.Component;

import java.util.Objects;

public record NetworkMessages(
    Component transportOnline,
    Component transportOffline
) {

    public NetworkMessages {
        Objects.requireNonNull(transportOnline, "transportOnline");
        Objects.requireNonNull(transportOffline, "transportOffline");
    }
}
