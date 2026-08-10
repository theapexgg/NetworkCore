package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;

import java.util.Set;

public enum PunishmentHistoryFilter {
    ALL("All", Set.of()),
    BANS("Bans", Set.of(PunishmentType.BAN)),
    MUTES("Mutes", Set.of(PunishmentType.MUTE)),
    WARNS("Warns", Set.of(PunishmentType.WARN)),
    BLACKLISTS("Blacklists", Set.of(PunishmentType.BLACKLIST));

    private final String label;
    private final Set<PunishmentType> types;

    PunishmentHistoryFilter(String label, Set<PunishmentType> types) {
        this.label = label;
        this.types = types;
    }

    public String label() {
        return this.label;
    }

    public Set<PunishmentType> types() {
        return this.types;
    }
}
