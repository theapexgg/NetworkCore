package ir.naiolix.networkcore.configuration.settings.messaging;

public record MessagingMessages(
    String onlyPlayer,
    String noPermission,
    String invalidArgument,
    String playerNotFound,
    String error,
    String emptyMessage,
    String selfMessage,
    String rateLimited,
    String muted,
    String targetIgnoring,
    String targetVanished,
    String noReplyTarget,
    String replyTargetOffline,
    String ignoreAdded,
    String ignoreRemoved,
    String ignoreEmpty,
    String ignoreListHeader,
    String privateSent,
    String privateReceived,
    String helpMsg,
    String helpReply,
    String helpIgnore,
    String helpIgnoreList
) {
}
