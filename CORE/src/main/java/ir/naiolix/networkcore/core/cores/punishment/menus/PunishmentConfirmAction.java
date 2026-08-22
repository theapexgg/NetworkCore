package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;

public enum PunishmentConfirmAction {
    BLACKLIST,
    KICK,
    WARN,
    UNBAN,
    UNMUTE,
    UNBLACKLIST;

    public boolean revoke() {
        return this == UNBAN || this == UNMUTE || this == UNBLACKLIST;
    }

    public PunishmentType type() {
        return switch (this) {
            case BLACKLIST, UNBLACKLIST -> PunishmentType.BLACKLIST;
            case KICK -> PunishmentType.KICK;
            case WARN -> PunishmentType.WARN;
            case UNBAN -> PunishmentType.BAN;
            case UNMUTE -> PunishmentType.MUTE;
        };
    }

    public String label() {
        return switch (this) {
            case BLACKLIST -> "Blacklist";
            case KICK -> "Kick";
            case WARN -> "Warn";
            case UNBAN -> "Unban";
            case UNMUTE -> "Unmute";
            case UNBLACKLIST -> "Unblacklist";
        };
    }
}
