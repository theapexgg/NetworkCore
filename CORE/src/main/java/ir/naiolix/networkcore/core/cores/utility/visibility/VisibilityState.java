package ir.naiolix.networkcore.core.cores.utility.visibility;

import java.time.Instant;
import java.util.UUID;

public record VisibilityState(
    UUID playerId,
    String playerName,
    String serverId,
    boolean vanished,
    boolean disguised,
    String disguiseName,
    String disguiseRank,
    String disguisePrefix,
    String disguiseSuffix,
    Instant updatedAt
) {

    public String visibleName() {
        if (this.disguised && this.disguiseName != null && !this.disguiseName.isBlank()) {
            return this.disguiseName;
        }

        return this.playerName;
    }

    public String rank() {
        if (this.disguiseRank == null || this.disguiseRank.isBlank()) {
            return "default";
        }

        return this.disguiseRank;
    }

    public String prefix() {
        return this.disguisePrefix == null ? "" : this.disguisePrefix;
    }

    public String suffix() {
        return this.disguiseSuffix == null ? "" : this.disguiseSuffix;
    }
}
