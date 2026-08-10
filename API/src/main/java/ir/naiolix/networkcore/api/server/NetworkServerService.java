package ir.naiolix.networkcore.api.server;

import java.util.Collection;
import java.util.Optional;

public interface NetworkServerService {

    Optional<NetworkServerSnapshot> findServer(String serverId);

    Collection<NetworkServerSnapshot> servers();
}
