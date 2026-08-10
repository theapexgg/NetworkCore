package ir.naiolix.networkcore.core.cores.grant.model;

import java.util.UUID;

public record GrantTarget(UUID uniqueId, String name, String input) {
}
