package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class ReportFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> REPORT_ALIASES = List.of();
        public static List<String> REPORTS_ALIASES = List.of();
        public static List<String> REPORTBAN_ALIASES = List.of();
        public static List<String> UNREPORTBAN_ALIASES = List.of();

        public static String REPORT_PERMISSION = "";
        public static String REPORTS_PERMISSION = "networkcore.reports.view";
        public static String REPORTBAN_PERMISSION = "networkcore.reports.ban";
        public static String UNREPORTBAN_PERMISSION = "networkcore.reports.unban";
    }

    public static class POLICY {
        public static int REPORT_COOLDOWN_SECONDS = 180;
        public static int GUI_MESSAGE_FREQUENCY_MS = 1200;
        public static int PAGE_SIZE = 28;
        public static boolean NOTIFY_STAFF = true;
    }

    public static class GUI {
        public static String TITLE = "<gold><bold>Reports</bold></gold> "
            + "<gray>|</gray> <dark_gray>{status}</dark_gray>";
        public static String STATUS_TITLE = "<gold>"
            + "<bold>Reports</bold></gold>";
        public static String BORDER_MATERIAL = "GRAY_STAINED_GLASS_PANE";
        public static String REPORT_MATERIAL = "PAPER";
        public static String ACTIVE_MATERIAL = "LIME_DYE";
        public static String CLAIMED_MATERIAL = "YELLOW_DYE";
        public static String ARCHIVED_MATERIAL = "BOOK";
        public static String DELETED_MATERIAL = "RED_DYE";
        public static String BACK_MATERIAL = "OAK_DOOR";
    }

    public static class MESSAGES {
        public static String REPORTED = "<gray>Report created</gray> <gray>|</gray> "
            + "<yellow>{target}</yellow> <gray>|</gray> <white>{reason}</white><gray>.";
        public static String COOLDOWN = "<red>Please wait <yellow>{time}</yellow> before "
            + "creating another report.";
        public static String REPORT_BANNED = "<red>You cannot create reports. "
            + "<gray>Reason: <white>{reason}</white></gray>";
        public static String REPORTBAN_CREATED = "<gray><yellow>{player}</yellow> cannot "
            + "create reports anymore. Reason: <white>{reason}</white><gray>.";
        public static String REPORTBAN_REVOKED = "<gray><yellow>{player}</yellow> can create "
            + "reports again. Reason: <white>{reason}</white><gray>.";
        public static String REPORTBAN_NOT_ACTIVE = "<yellow>That player is not report banned.";
        public static String PLAYER_NOT_FOUND = "<red>That player was not found on the network.";
        public static String LOAD_FAILED = "<red>Could not load reports.";
        public static String UPDATE_FAILED = "<red>Could not update that report.";
        public static String STATUS_UPDATED = "<gray>Report for <yellow>{player}</yellow> is now "
            + "<yellow>{status}</yellow><gray>.";
        public static String HELP_REPORT = "<gray>Use <yellow>/report <player> [reason]</yellow>.";
        public static String HELP_REPORTBAN = "<gray>Use <yellow>/reportban <player> "
            + "[reason]</yellow>.";
        public static String HELP_UNREPORTBAN = "<gray>Use <yellow>/unreportban <player> "
            + "[reason]</yellow>.";
    }

    public ReportFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
