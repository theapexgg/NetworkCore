package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.punishment.utils.TargetKeyFactory;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class CommandTargetResolver {

    private final PlayerNetworkApiService players;

    public CommandTargetResolver(PlayerNetworkApiService players) {
        this.players = players;
    }

    public CompletionStage<Optional<CommandTarget>> resolve(String input, boolean allowIp) {
        PunishmentTargetType type = TargetKeyFactory.targetType(input);

        if (type == PunishmentTargetType.IP) {
            if (!allowIp) {
                return CompletableFuture.completedFuture(Optional.empty());
            }

            return CompletableFuture.completedFuture(Optional.of(new CommandTarget(
                PunishmentTargetType.IP,
                null,
                "IP target",
                TargetKeyFactory.ip(input),
                "IP target"
            )));
        }

        String lookup = VisibilityNames.lookupName(input);
        return this.players.findOnline(lookup).thenCompose(online -> {
            NetworkPlayerSnapshot snapshot = online.orElse(null);

            if (snapshot != null) {
                return CompletableFuture.completedFuture(Optional.of(new CommandTarget(
                    PunishmentTargetType.PLAYER,
                    snapshot.uniqueId(),
                    snapshot.name(),
                    TargetKeyFactory.player(snapshot.uniqueId()),
                    snapshot.name()
                )));
            }

            return this.players.findActivity(lookup).thenApply(activity -> {
                if (activity.isPresent()) {
                    return activity.map(this::fromActivity);
                }
                return fromBukkit(lookup);
            });
        });
    }

    private Optional<CommandTarget> fromBukkit(String lookup) {
        OfflinePlayer offline;
        try {
            offline = Bukkit.getOfflinePlayer(UUID.fromString(lookup));
        } catch (IllegalArgumentException ignored) {
            offline = Bukkit.getOfflinePlayer(lookup);
        }
        if (offline == null || offline.getUniqueId() == null) {
            return Optional.empty();
        }
        String name = offline.getName() == null || offline.getName().isBlank()
            ? lookup
            : offline.getName();
        return Optional.of(new CommandTarget(
            PunishmentTargetType.PLAYER,
            offline.getUniqueId(),
            name,
            TargetKeyFactory.player(offline.getUniqueId()),
            name
        ));
    }

    private CommandTarget fromActivity(NetworkPlayerActivity activity) {
        return new CommandTarget(
            PunishmentTargetType.PLAYER,
            activity.uniqueId(),
            activity.name(),
            TargetKeyFactory.player(activity.uniqueId()),
            activity.name()
        );
    }
}
