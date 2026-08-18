package ir.naiolix.networkcore.api.player;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface PlayerNetworkService {

    CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName);

    CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId);

    CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName);

    CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId);

    Collection<NetworkPlayerSnapshot> onlinePlayers();
}
