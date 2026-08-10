package ir.naiolix.networkcore.api;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class NetworkCoreAPI {

    private static final AtomicReference<NetworkCoreServices> SERVICES = new AtomicReference<>();

    private NetworkCoreAPI() {
    }

    public static NetworkCoreServices get() {
        NetworkCoreServices services = SERVICES.get();

        if (services == null) {
            throw new IllegalStateException("NetworkCore API is not available.");
        }

        return services;
    }

    public static Optional<NetworkCoreServices> find() {
        return Optional.ofNullable(SERVICES.get());
    }

    public static void install(NetworkCoreServices services) {
        NetworkCoreServices checked = Objects.requireNonNull(services, "services");

        if (!SERVICES.compareAndSet(null, checked)) {
            throw new IllegalStateException("NetworkCore API is already installed.");
        }
    }

    public static void uninstall(NetworkCoreServices services) {
        SERVICES.compareAndSet(services, null);
    }
}
