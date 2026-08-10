package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;

import java.util.UUID;

public record CommandTarget(
    PunishmentTargetType type,
    UUID uniqueId,
    String name,
    String key,
    String input
) {
}
