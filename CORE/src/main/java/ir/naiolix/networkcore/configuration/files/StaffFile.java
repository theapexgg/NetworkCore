package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class StaffFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> STAFFCHAT_ALIASES = List.of("sc");
        public static List<String> ADMINCHAT_ALIASES = List.of("ac");
        public static List<String> HELPOP_ALIASES = List.of();
        public static List<String> STAFFLIST_ALIASES = List.of("staffonline");

        public static String STAFFCHAT_PERMISSION = "networkcore.staff.chat";
        public static String ADMINCHAT_PERMISSION = "networkcore.staff.adminchat";
        public static String HELPOP_PERMISSION = "";
        public static String STAFFLIST_PERMISSION = "networkcore.staff.list";
        public static String RECEIVE_STAFF_PERMISSION = "networkcore.staff.receive";
        public static String RECEIVE_ADMIN_PERMISSION = "networkcore.staff.admin.receive";
        public static String RECEIVE_ALERT_PERMISSION = "networkcore.staff.alert.receive";
    }

    public static class CHANNELS {
        public static int STAFFCHAT_RATE_LIMIT_MS = 750;
        public static int ADMINCHAT_RATE_LIMIT_MS = 750;
        public static int HELPOP_RATE_LIMIT_MS = 5000;
        public static int MAX_MESSAGE_LENGTH = 300;
        public static String STAFFCHAT_FORMAT = "<gray>[</gray>"
            + "<gold><bold>STAFF</bold></gold>"
            + "<gray>]</gray> <gray>[{server}]</gray> "
            + "{prefix}<white>{sender}</white>{suffix} <gray>›</gray> <gray>{message}</gray>";
        public static String ADMINCHAT_FORMAT = "<gray>[</gray>"
            + "<gold><bold>ADMIN</bold></gold>"
            + "<gray>]</gray> <gray>[{server}]</gray> "
            + "{prefix}<white>{sender}</white>{suffix} <gray>›</gray> <gray>{message}</gray>";
        public static String HELPOP_FORMAT = "<gray>[</gray>"
            + "<gold><bold>HELPOP</bold></gold>"
            + "<gray>]</gray> <gray>[{server}]</gray> "
            + "{prefix}<white>{sender}</white>{suffix} <gray>›</gray> <gray>{message}</gray>";
        public static String STAFF_TRANSFER_FORMAT = "<gray>[</gray>"
            + "<gold><bold>STAFF</bold></gold>"
            + "<gray>]</gray> <white>{player}</white> <gray>moved</gray> "
            + "<yellow>{from}</yellow> <gray>→</gray> <yellow>{to}</yellow><gray>.</gray>";
    }

    public static class MESSAGES {
        public static String NO_PERMISSION = "<red>You do not have access to this channel.";
        public static String INVALID_ARGUMENT = "<gray>Use <yellow>/{command} <message></yellow>.";
        public static String ERROR = "<red>Could not send that staff message.";
        public static String EMPTY_MESSAGE = "<red>Your message cannot be empty.";
        public static String RATE_LIMITED = "<red>Please wait before sending another alert.";
        public static String TRANSPORT_UNAVAILABLE = "<red>Network messaging is not ready yet.";
        public static String HELPOP_SENT = "<gray>Your help request was sent to online staff.";
        public static String HELP_STAFFCHAT = "<gray>Use <yellow>/staffchat <message></yellow>.";
        public static String HELP_ADMINCHAT = "<gray>Use <yellow>/adminchat <message></yellow>.";
        public static String HELP_HELPOP = "<gray>Use <yellow>/helpop <message></yellow>.";
        public static String HELP_STAFFLIST = "<gray>Use <yellow>/stafflist</yellow>.";
        public static String STAFFLIST_HEADER = "<gray>[</gray>"
            + "<gold><bold>STAFF</bold></gold>"
            + "<gray>]</gray> <gray>Online</gray> <gray>|</gray> <yellow>{count}</yellow>";
        public static String STAFFLIST_EMPTY = "<gray>No staff members are online right now.";
        public static String STAFFLIST_SERVER_LINE = "<gray>•</gray> <yellow>{server}</yellow> "
            + "<gray>|</gray> <white>{count}</white> <gray>online</gray> "
            + "<gray>|</gray> <white>{players}</white>";
    }

    public StaffFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
