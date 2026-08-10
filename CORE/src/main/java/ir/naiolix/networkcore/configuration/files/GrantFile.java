package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class GrantFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> GRANT_ALIASES = List.of();
        public static String GRANT_PERMISSION = "networkcore.grant.use";
    }

    public static class POLICY {
        public static List<String> RANKS = List.of();
        public static List<String> DURATION_TEMPLATES = List.of("30d", "90d", "permanent");
        public static List<String> REASON_TEMPLATES = List.of(
            "Promotion",
            "Purchase",
            "Event reward"
        );
        public static String RANK_PERMISSION_FORMAT = "networkcore.grant.rank.{rank}";
        public static String DEFAULT_DURATION = "permanent";
        public static String DEFAULT_REASON = "No Reason";
    }

    public static class GUI {
        public static String TITLE = "<gold><bold>Grant</bold></gold> "
            + "<gray>|</gray> <dark_gray>{player}</dark_gray>";
        public static String BORDER_MATERIAL = "GRAY_STAINED_GLASS_PANE";
        public static String PREVIOUS_MATERIAL = "ARROW";
        public static String NEXT_MATERIAL = "ARROW";
        public static String BACK_MATERIAL = "OAK_DOOR";
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to grants.";
        public static String INVALID_ARGUMENT = "<gray>Use <yellow>/grant <player> "
            + "[rank] [time] [reason]</yellow>.";
        public static String PLAYER_NOT_FOUND = "<red>That player was not found. "
            + "<gray>They must be online once or saved in history.</gray>";
        public static String GROUP_NOT_ALLOWED = "<red>That rank is not grantable here.";
        public static String RANK_NO_PERMISSION = "<red>You cannot grant the "
            + "<yellow>{rank}</yellow> rank.";
        public static String LUCKPERMS_UNAVAILABLE = "<red>LuckPerms is not available.";
        public static String ERROR = "<red>Something went wrong while granting that rank.";
        public static String GRANTED = "<gray>Granted <yellow>{rank}</yellow> to "
            + "<yellow>{player}</yellow> <gray>|</gray> "
            + "<gray>Duration: <yellow>{duration}</yellow> "
            + "<gray>|</gray> Reason: <white>{reason}</white><gray>.";
        public static String HELP_GRANT = "<gray>Use <yellow>/grant <player> "
            + "[rank] [time] [reason]</yellow>.";
    }

    public GrantFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
