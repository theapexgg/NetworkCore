package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;

public final class NetworkFile extends StaticConfig {

    public static class COMMANDS {
        public static java.util.List<String> SEND_ALIASES = java.util.List.of();
        public static java.util.List<String> SENDALL_ALIASES = java.util.List.of();
        public static java.util.List<String> ALERT_ALIASES = java.util.List.of("nalert");
        public static java.util.List<String> BROADCAST_ALIASES = java.util.List.of("bc", "nbroadcast");

        public static String SEND_PERMISSION = "networkcore.network.send";
        public static String SENDALL_PERMISSION = "networkcore.network.sendall";
        public static String ALERT_PERMISSION = "networkcore.network.alert";
        public static String BROADCAST_PERMISSION = "networkcore.network.broadcast";
    }

    public static class SERVER {
        public static String ID = "auto";
        public static String DISPLAY_NAME = "auto";
        public static boolean PUBLICLY_VISIBLE = true;
    }


    public static class NOTIFICATIONS {
        public static boolean SERVER_LIFECYCLE_ENABLED = true;
        public static boolean SERVER_LIFECYCLE_NOTIFY_LOCAL_SERVER = false;
        public static java.util.List<String> SERVER_LIFECYCLE_RECEIVE_PERMISSIONS = java.util.List.of(
            "networkcore.server.notify",
            "networkcore.staff.receive",
            "networkcore.staff.alert.receive"
        );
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

    public static class MESSAGES {
        public static String TRANSPORT_ONLINE = "<gray>Network transport is "
            + "<yellow>online</yellow>.";
        public static String TRANSPORT_OFFLINE = "<gray>Network transport is <red>offline</red>.";
    }

    public NetworkFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
