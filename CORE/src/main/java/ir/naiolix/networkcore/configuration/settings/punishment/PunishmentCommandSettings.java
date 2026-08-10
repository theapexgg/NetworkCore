package ir.naiolix.networkcore.configuration.settings.punishment;

import java.util.List;

public record PunishmentCommandSettings(
    List<String> banAliases,
    List<String> tempBanAliases,
    List<String> unbanAliases,
    List<String> muteAliases,
    List<String> tempMuteAliases,
    List<String> unmuteAliases,
    List<String> warnAliases,
    List<String> kickAliases,
    List<String> blacklistAliases,
    List<String> unblacklistAliases,
    List<String> historyAliases,
    List<String> punishmentsAliases,
    List<String> punishAliases,
    List<String> staffHistoryAliases,
    String banPermission,
    String tempBanPermission,
    String unbanPermission,
    String mutePermission,
    String tempMutePermission,
    String unmutePermission,
    String warnPermission,
    String kickPermission,
    String blacklistPermission,
    String unblacklistPermission,
    String historyPermission,
    String punishmentsPermission,
    String punishPermission,
    String staffHistoryPermission
) {

    public PunishmentCommandSettings {
        banAliases = List.copyOf(banAliases);
        tempBanAliases = List.copyOf(tempBanAliases);
        unbanAliases = List.copyOf(unbanAliases);
        muteAliases = List.copyOf(muteAliases);
        tempMuteAliases = List.copyOf(tempMuteAliases);
        unmuteAliases = List.copyOf(unmuteAliases);
        warnAliases = List.copyOf(warnAliases);
        kickAliases = List.copyOf(kickAliases);
        blacklistAliases = List.copyOf(blacklistAliases);
        unblacklistAliases = List.copyOf(unblacklistAliases);
        historyAliases = List.copyOf(historyAliases);
        punishmentsAliases = List.copyOf(punishmentsAliases);
        punishAliases = List.copyOf(punishAliases);
        staffHistoryAliases = List.copyOf(staffHistoryAliases);
    }
}
