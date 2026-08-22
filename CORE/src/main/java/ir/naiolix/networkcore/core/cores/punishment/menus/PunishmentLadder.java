package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;

import java.util.List;

public record PunishmentLadder(
    PunishmentType type,
    String category,
    List<String> steps,
    boolean template
) {

    public int size() {
        return this.steps.isEmpty() ? 1 : this.steps.size();
    }
}
