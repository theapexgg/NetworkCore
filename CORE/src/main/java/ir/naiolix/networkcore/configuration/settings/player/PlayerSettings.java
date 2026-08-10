package ir.naiolix.networkcore.configuration.settings.player;

import java.util.Objects;

public record PlayerSettings(
    PlayerCommandSettings commands,
    PlayerNetworkSettings network,
    PlayerMessages messages
) {

    public PlayerSettings {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(messages, "messages");
    }
}
