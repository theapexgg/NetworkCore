package ir.naiolix.networkcore.api.player;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class UnavailablePlayerNetworkService implements PlayerNetworkService {

    public static final UnavailablePlayerNetworkService INSTANCE =
        new UnavailablePlayerNetworkService();

    private UnavailablePlayerNetworkService() {
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return List.of();
    }
}
