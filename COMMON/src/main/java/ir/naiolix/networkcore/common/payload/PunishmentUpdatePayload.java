package ir.naiolix.networkcore.common.payload;

public record PunishmentUpdatePayload(
    PayloadKind kind,
    String punishmentId,
    String action,
    String type,
    String targetType,
    String targetKey,
    String targetId,
    String targetName,
    String issuerId,
    String issuerName,
    String reason,
    String sourceServer,
    String createdAt,
    String expiresAt,
    boolean active,
    long sentAt
) {

    public PunishmentUpdatePayload {
        if (kind != PayloadKind.PUNISHMENT_UPDATE) {
            throw new IllegalArgumentException("kind must be PUNISHMENT_UPDATE");
        }

        if (punishmentId == null || punishmentId.isBlank()) {
            throw new IllegalArgumentException("punishment id cannot be blank");
        }

        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action cannot be blank");
        }
    }
}
