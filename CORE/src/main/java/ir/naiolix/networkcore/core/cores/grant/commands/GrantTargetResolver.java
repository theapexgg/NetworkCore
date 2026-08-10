package ir.naiolix.networkcore.core.cores.grant.commands;

import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.grant.model.GrantTarget;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class GrantTargetResolver {

    private final PlayerNetworkApiService players;

    public GrantTargetResolver(PlayerNetworkApiService players) {
        this.players = players;
    }

    public CompletionStage<Optional<GrantTarget>> resolve(String input) {
        String lookup = VisibilityNames.lookupName(input);
        return this.players.findOnline(lookup).thenCompose(online -> {
            NetworkPlayerSnapshot snapshot = online.orElse(null);

            if (snapshot != null) {
                return CompletableFuture.completedFuture(Optional.of(new GrantTarget(
                    snapshot.uniqueId(),
                    snapshot.name(),
                    input
                )));
            }

            return this.players.findActivity(lookup).thenApply(activity -> activity
                .map(this::fromActivity));
        });
    }

    private GrantTarget fromActivity(NetworkPlayerActivity activity) {
        return new GrantTarget(activity.uniqueId(), activity.name(), activity.name());
    }
}
