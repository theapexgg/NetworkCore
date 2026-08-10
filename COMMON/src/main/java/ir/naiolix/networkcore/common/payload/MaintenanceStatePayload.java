package ir.naiolix.networkcore.common.payload;

public record MaintenanceStatePayload(
    PayloadKind kind,
    boolean enabled,
    String issuerName,
    String reason,
    long timestamp
) {

    public MaintenanceStatePayload {
        if (kind != PayloadKind.MAINTENANCE_STATE) {
            throw new IllegalArgumentException("kind must be MAINTENANCE_STATE");
        }
    }
}
