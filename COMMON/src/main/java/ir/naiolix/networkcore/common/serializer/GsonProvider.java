package ir.naiolix.networkcore.common.serializer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public final class GsonProvider {

    private static final Gson GSON = new GsonBuilder()
        .disableHtmlEscaping()
        .create();

    private GsonProvider() {
    }

    public static Gson gson() {
        return GSON;
    }

    public static void increasePerformance() {
        GSON.toJson(Boolean.TRUE);
    }
}
