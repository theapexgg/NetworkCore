package ir.naiolix.networkcore.core.cores.player.service;

import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.core.cores.player.cache.PlayerPresenceCache;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerActivityRepository;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class PlayerNetworkApiService implements PlayerNetworkService {

    private final PlayerPresenceCache presenceCache;
    private final PlayerActivityRepository activityRepository;

    public PlayerNetworkApiService(
        PlayerPresenceCache presenceCache,
        PlayerActivityRepository activityRepository
    ) {
        this.presenceCache = presenceCache;
        this.activityRepository = activityRepository;
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName) {
        Optional<NetworkPlayerSnapshot> direct = this.presenceCache.find(
            VisibilityNames.lookupName(playerName)
        );

        if (direct.isPresent()) {
            return CompletableFuture.completedFuture(direct);
        }

        return CompletableFuture.completedFuture(
            VisibilityNames.networkPlayer(playerName, this.presenceCache.onlinePlayers())
        );
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId) {
        return CompletableFuture.completedFuture(this.presenceCache.find(uniqueId));
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName) {
        return this.activityRepository.findActivity(VisibilityNames.lookupName(playerName));
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return this.activityRepository.findActivity(uniqueId);
    }

    @Override
    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return this.presenceCache.onlinePlayers();
    }
}
