package ir.naiolix.networkcore.common.payload;

import ir.naiolix.networkcore.common.serializer.GsonProvider;

import java.util.Optional;

public final class PayloadCodec {

    private PayloadCodec() {
    }

    public static String encode(Object payload) {
        return GsonProvider.gson().toJson(payload);
    }

    public static Optional<PayloadEnvelope> envelope(String payload) {
        try {
            return Optional.ofNullable(
                GsonProvider.gson().fromJson(payload, PayloadEnvelope.class)
            );
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    public static <T> Optional<T> decode(String payload, Class<T> type) {
        try {
            return Optional.ofNullable(GsonProvider.gson().fromJson(payload, type));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }
}
