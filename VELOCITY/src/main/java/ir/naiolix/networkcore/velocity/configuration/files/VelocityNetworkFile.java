package ir.naiolix.networkcore.velocity.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class VelocityNetworkFile extends StaticConfig {

    public static class SERVER {
        public static String ID = "Proxy-01";
        public static String DISPLAY_NAME = "Proxy-01";
        public static boolean PUBLICLY_VISIBLE = false;
    }

    public static class TRANSPORT {
        public static String NAMESPACE = "networkcore";
        public static String SECURITY_SECRET = "change-this-network-secret";
        public static int PROTOCOL_VERSION = 1;
        public static int OUTBOUND_QUEUE_CAPACITY = 4096;
        public static int DEDUPLICATION_CAPACITY = 32768;
        public static int DEDUPLICATION_TTL_MS = 120000;
        public static int RECONNECT_DELAY_MS = 3000;
    }

    public static class NOTIFICATIONS {
        public static boolean SERVER_LIFECYCLE_ENABLED = true;
        public static List<String> SERVER_LIFECYCLE_RECEIVE_PERMISSIONS = List.of(
            "networkcore.server.notify",
            "networkcore.staff.receive",
            "networkcore.staff.alert.receive"
        );
        public static int SERVER_LIFECYCLE_PING_INTERVAL_MS = 5000;
        public static boolean SERVER_LIFECYCLE_PING_WATCHER = true;
        public static boolean SERVER_LIFECYCLE_NOTIFY_INITIAL_STATE = false;
    }

    public VelocityNetworkFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
