package ir.naiolix.networkcore.velocity.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class VelocityPlayerFile extends StaticConfig {

    public static class NETWORK {
        public static List<String> HIDDEN_SERVERS = List.of("dev");
        public static List<String> SERVER_DISPLAY_NAMES = List.of();
        public static String HIDDEN_BYPASS_PERMISSION = "networkcore.server.hidden";
        public static String STAFF_TRANSFER_ALERT_PERMISSION = "networkcore.staff.transfer.alert";
        public static List<String> STAFF_TRANSFER_RECEIVE_PERMISSIONS = List.of(
            "networkcore.staff.receive",
            "networkcore.staff.alert.receive",
            "networkcore.staff.admin.receive",
            "networkcore.staff.transfer.alert"
        );
        public static int HEARTBEAT_INTERVAL_MS = 5000;
    }

    public VelocityPlayerFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
