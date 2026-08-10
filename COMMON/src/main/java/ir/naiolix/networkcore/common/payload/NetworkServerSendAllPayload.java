package ir.naiolix.networkcore.common.payload;

public record NetworkServerSendAllPayload(
    PayloadKind kind,
    String sourceServerId,
    String targetServerId,
    String issuerName,
    long timestamp
) {
}
