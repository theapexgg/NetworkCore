package ir.naiolix.networkcore.configuration.settings;

import ir.naiolix.networkcore.common.network.RedisBusSettings;

import java.util.Objects;

public record NetworkSettings(
    RedisBusSettings bus,
    NetworkMessages messages,
    NetworkLifecycleNotifySettings lifecycleNotify
) {

    public NetworkSettings {
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(lifecycleNotify, "lifecycleNotify");
    }
}
