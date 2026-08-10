package ir.naiolix.networkcore.configuration.settings.messaging;

import java.util.List;

public record MessagingCommandSettings(
    List<String> msgAliases,
    List<String> replyAliases,
    List<String> ignoreAliases,
    List<String> ignoreListAliases,
    String msgPermission,
    String replyPermission,
    String ignorePermission,
    String ignoreListPermission
) {
}
