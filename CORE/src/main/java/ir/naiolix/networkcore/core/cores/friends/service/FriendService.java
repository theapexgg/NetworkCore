package ir.naiolix.networkcore.core.cores.friends.service;

import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.friends.model.FriendRecord;
import ir.naiolix.networkcore.core.cores.friends.repository.FriendRepository;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public final class FriendService {

    private final FriendRepository repository;
    private final PlayerNetworkApiService players;

    public FriendService(FriendRepository repository, PlayerNetworkApiService players) {
        this.repository = repository;
        this.players = players;
    }

    public FriendRepository repository() {
        return this.repository;
    }

    public CompletionStage<Optional<PlayerIdentity>> resolve(String name) {
        String lookup = VisibilityNames.lookupName(name);
        return this.players.findOnline(lookup).thenCompose(online -> {
            if (online.isPresent()) {
                NetworkPlayerSnapshot snapshot = online.get();
                return java.util.concurrent.CompletableFuture.completedFuture(Optional.of(
                    new PlayerIdentity(snapshot.uniqueId(), snapshot.name())
                ));
            }

            return this.players.findActivity(lookup)
                .thenApply(activity -> activity.map(this::identity));
        });
    }

    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return this.players.onlinePlayers();
    }

    public CompletionStage<List<FriendRecord>> friends(UUID playerId) {
        return this.repository.friends(playerId);
    }

    public CompletionStage<List<FriendRecord>> pending(UUID playerId) {
        return this.repository.pending(playerId);
    }

    private PlayerIdentity identity(NetworkPlayerActivity activity) {
        return new PlayerIdentity(activity.uniqueId(), activity.name());
    }

    public record PlayerIdentity(UUID uniqueId, String name) {
    }
}
