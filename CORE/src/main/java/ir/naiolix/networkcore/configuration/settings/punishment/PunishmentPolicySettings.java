package ir.naiolix.networkcore.configuration.settings.punishment;

import java.time.Duration;
import java.util.List;

public record PunishmentPolicySettings(
    Duration defaultBanDuration,
    Duration defaultMuteDuration,
    Duration maxTemporaryDuration,
    int reasonMinLength,
    int reasonMaxLength,
    int historyLimit,
    boolean blockChatWhenMuted,
    boolean blockPrivateMessagesWhenMuted,
    boolean enforceLoginBans,
    boolean enforceIpBlacklist,
    List<String> onlineBanJailCommands,
    String banScopeMode,
    List<String> banEnforcedServers,
    List<String> banExemptServers
) {

    public PunishmentPolicySettings {
        onlineBanJailCommands = List.copyOf(onlineBanJailCommands);
        banEnforcedServers = List.copyOf(banEnforcedServers);
        banExemptServers = List.copyOf(banExemptServers);
    }
}
