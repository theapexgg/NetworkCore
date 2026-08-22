package ir.naiolix.networkcore.core.cores.punishment.menus;

import java.time.Instant;
import java.util.Optional;

public record PunishmentLadderChoice(
    String category,
    int tier,
    int maxTier,
    String duration,
    Optional<Instant> expiresAt,
    boolean template
) {
}
