package ir.naiolix.networkcore.api.messaging;

public enum PrivateMessageResult {
    SENT,
    SENDER_MUTED,
    TARGET_NOT_FOUND,
    TARGET_IGNORING,
    TARGET_VANISHED,
    RATE_LIMITED,
    EMPTY_MESSAGE,
    SELF_MESSAGE,
    TRANSPORT_UNAVAILABLE,
    FAILED
}
