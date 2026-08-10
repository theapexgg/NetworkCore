package ir.naiolix.networkcore.common.network;

import com.google.gson.Gson;
import ir.naiolix.networkcore.common.serializer.GsonProvider;

public final class NetworkFrameCodec {

    private final Gson gson;

    public NetworkFrameCodec() {
        this.gson = GsonProvider.gson();
    }

    public String encode(NetworkFrame frame) {
        return this.gson.toJson(frame);
    }

    public NetworkFrame decode(String value) {
        NetworkFrame frame = this.gson.fromJson(value, NetworkFrame.class);

        if (frame == null) {
            throw new IllegalArgumentException("Network frame cannot be null.");
        }

        return frame;
    }
}
