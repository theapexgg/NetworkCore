package ir.naiolix.networkcore.velocity.configuration.settings;

import ir.naiolix.networkcore.common.network.RedisBusSettings;

import java.util.Objects;

public record VelocitySettings(
    RedisBusSettings redisBus,
    VelocityRuntimeSettings runtime,
    VelocityPlayerSettings player,
    VelocityServerNotifySettings serverNotify
) {

    public VelocitySettings {
        Objects.requireNonNull(redisBus, "redisBus");
        Objects.requireNonNull(runtime, "runtime");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(serverNotify, "serverNotify");
    }
}
