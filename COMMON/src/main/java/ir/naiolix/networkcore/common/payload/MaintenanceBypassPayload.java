package ir.naiolix.networkcore.common.payload;

public record MaintenanceBypassPayload(
    PayloadKind kind,
    String playerName,
    String issuerName,
    long timestamp
) {

    public MaintenanceBypassPayload {
        if (kind != PayloadKind.MAINTENANCE_BYPASS) {
            throw new IllegalArgumentException("kind must be MAINTENANCE_BYPASS");
        }
    }
}
