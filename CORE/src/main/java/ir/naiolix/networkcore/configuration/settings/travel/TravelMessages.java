package ir.naiolix.networkcore.configuration.settings.travel;

import java.util.Objects;

public record TravelMessages(
    String onlyPlayer,
    String noPermission,
    String invalidArgument,
    String playerNotFound,
    String commandDisabled,
    String error,
    String homeSet,
    String homeDeleted,
    String homeNotFound,
    String homeLimit,
    String homeEmpty,
    String warpSet,
    String warpDeleted,
    String warpNotFound,
    String warpEmpty,
    String spawnSet,
    String spawnNotSet,
    String teleportStart,
    String teleportDone,
    String teleportCancelled,
    String differentServer,
    String helpHome,
    String helpSetHome,
    String helpDeleteHome,
    String helpWarp,
    String helpSetWarp,
    String helpDeleteWarp
) {

    public TravelMessages {
        Objects.requireNonNull(onlyPlayer, "onlyPlayer");
        Objects.requireNonNull(noPermission, "noPermission");
        Objects.requireNonNull(invalidArgument, "invalidArgument");
        Objects.requireNonNull(commandDisabled, "commandDisabled");
        Objects.requireNonNull(error, "error");
    }
}
