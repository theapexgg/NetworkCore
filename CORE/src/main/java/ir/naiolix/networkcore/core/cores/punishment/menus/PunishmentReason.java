package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;

public record PunishmentReason(
    PunishmentType type,
    String name,
    String duration,
    String reason
) {
}
