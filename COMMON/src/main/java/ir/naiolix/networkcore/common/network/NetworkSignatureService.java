package ir.naiolix.networkcore.common.network;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

public final class NetworkSignatureService {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;
    private final ThreadLocal<Mac> mac;

    public NetworkSignatureService(String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        this.key = new SecretKeySpec(bytes, ALGORITHM);
        this.mac = ThreadLocal.withInitial(this::createMac);
    }

    public String sign(NetworkFrame frame) {
        Mac current = this.mac.get();
        current.reset();

        byte[] signed = current.doFinal(canonical(frame).getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(signed);
    }

    public boolean verify(NetworkFrame frame) {
        if (frame.signature() == null || frame.signature().isBlank()) {
            return false;
        }

        String expected = sign(frame);
        byte[] left = expected.getBytes(StandardCharsets.UTF_8);
        byte[] right = frame.signature().getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(left, right);
    }

    private Mac createMac() {
        try {
            Mac created = Mac.getInstance(ALGORITHM);
            created.init(this.key);
            return created;
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                "Unable to initialize network signature service.",
                exception
            );
        }
    }

    private String canonical(NetworkFrame frame) {
        StringBuilder builder = new StringBuilder(192);

        appendField(builder, frame.id().toString());
        appendField(builder, Integer.toString(frame.protocolVersion()));
        appendField(builder, frame.channel().name());
        appendField(builder, frame.type().name());
        appendField(builder, frame.sourceNode());
        appendField(builder, frame.targetNode());
        appendField(builder, Long.toString(frame.createdAtEpochMilli()));
        appendField(builder, frame.payload());

        return builder.toString();
    }

    private void appendField(StringBuilder builder, String value) {
        String safeValue = value == null ? "" : value;

        builder.append(safeValue.length());
        builder.append(':');
        builder.append(safeValue);
    }
}
