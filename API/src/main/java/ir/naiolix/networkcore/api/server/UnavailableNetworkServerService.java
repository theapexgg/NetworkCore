package ir.naiolix.networkcore.api.server;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class UnavailableNetworkServerService implements NetworkServerService {

    public static final UnavailableNetworkServerService INSTANCE =
        new UnavailableNetworkServerService();

    private UnavailableNetworkServerService() {
    }

    @Override
    public Optional<NetworkServerSnapshot> findServer(String serverId) {
        return Optional.empty();
    }

    @Override
    public Collection<NetworkServerSnapshot> servers() {
        return List.of();
    }
}
