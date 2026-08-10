package ir.naiolix.networkcore.configuration.settings;

import java.util.List;
import java.util.Objects;

public record NetworkLifecycleNotifySettings(
    boolean enabled,
    boolean notifyLocalServer,
    List<String> receivePermissions
) {

    public NetworkLifecycleNotifySettings {
        Objects.requireNonNull(receivePermissions, "receivePermissions");
    }
}
