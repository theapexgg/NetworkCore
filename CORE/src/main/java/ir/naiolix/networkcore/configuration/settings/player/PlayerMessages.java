package ir.naiolix.networkcore.configuration.settings.player;

public record PlayerMessages(
    String onlyPlayer,
    String noPermission,
    String invalidArgument,
    String playerNotFound,
    String error,
    String transferRequested,
    String transferDenied,
    String serverUnknown,
    String serverCurrent,
    String findOnline,
    String findOffline,
    String seenOnline,
    String seenOffline,
    String ping,
    String helpHub,
    String helpServer,
    String helpFind,
    String helpSeen,
    String helpPing
) {
}
