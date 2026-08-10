package ir.naiolix.networkcore.api.punishment;

public enum PunishmentResult {
    CREATED,
    REVOKED,
    TARGET_NOT_FOUND,
    ALREADY_ACTIVE,
    NOT_ACTIVE,
    INVALID_DURATION,
    INVALID_REASON,
    TRANSPORT_UNAVAILABLE,
    FAILED
}
