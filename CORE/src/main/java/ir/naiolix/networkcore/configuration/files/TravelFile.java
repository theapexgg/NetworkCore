package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class TravelFile extends StaticConfig {

    public static class COMMANDS {
        public static boolean HOME_ENABLED = true;
        public static boolean HOMES_ENABLED = true;
        public static boolean SET_HOME_ENABLED = true;
        public static boolean DELETE_HOME_ENABLED = true;
        public static boolean WARP_ENABLED = true;
        public static boolean WARPS_ENABLED = true;
        public static boolean SET_WARP_ENABLED = true;
        public static boolean DELETE_WARP_ENABLED = true;
        public static boolean SPAWN_ENABLED = true;
        public static boolean SET_SPAWN_ENABLED = true;

        public static List<String> HOME_ALIASES = List.of();
        public static List<String> HOMES_ALIASES = List.of("homelist");
        public static List<String> SET_HOME_ALIASES = List.of("createhome");
        public static List<String> DELETE_HOME_ALIASES = List.of("delhome", "removehome");
        public static List<String> WARP_ALIASES = List.of();
        public static List<String> WARPS_ALIASES = List.of("warplist");
        public static List<String> SET_WARP_ALIASES = List.of("createwarp");
        public static List<String> DELETE_WARP_ALIASES = List.of("delwarp", "removewarp");
        public static List<String> SPAWN_ALIASES = List.of();
        public static List<String> SET_SPAWN_ALIASES = List.of();

        public static String HOME_PERMISSION = "networkcore.travel.home";
        public static String HOMES_PERMISSION = "networkcore.travel.homes";
        public static String SET_HOME_PERMISSION = "networkcore.travel.sethome";
        public static String DELETE_HOME_PERMISSION = "networkcore.travel.delhome";
        public static String WARP_PERMISSION = "networkcore.travel.warp";
        public static String WARPS_PERMISSION = "networkcore.travel.warps";
        public static String SET_WARP_PERMISSION = "networkcore.travel.setwarp";
        public static String DELETE_WARP_PERMISSION = "networkcore.travel.delwarp";
        public static String SPAWN_PERMISSION = "networkcore.travel.spawn";
        public static String SET_SPAWN_PERMISSION = "networkcore.travel.setspawn";
    }

    public static class POLICY {
        public static int DEFAULT_HOME_LIMIT = 3;
        public static int TELEPORT_DELAY_SECONDS = 3;
        public static boolean CANCEL_ON_MOVE = true;
        public static String HOME_LIMIT_BYPASS_PERMISSION = "networkcore.travel.home.unlimited";
    }

    public static class GUI {
        public static String BORDER_MATERIAL = "GRAY_STAINED_GLASS_PANE";
        public static String HOME_MATERIAL = "RED_BED";
        public static String WARP_MATERIAL = "ENDER_PEARL";
        public static String EMPTY_MATERIAL = "BARRIER";
        public static String PREVIOUS_MATERIAL = "ARROW";
        public static String NEXT_MATERIAL = "ARROW";
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This command can only be used by players.";
        public static String NO_PERMISSION = "<red>You do not have permission to do that.";
        public static String INVALID_ARGUMENT = "<red>That command usage is not valid.";
        public static String PLAYER_NOT_FOUND = "<red>That player could not be found.";
        public static String COMMAND_DISABLED = "<red>That travel command is disabled.";
        public static String ERROR = "<red>Something went wrong while running that command.";
        public static String HOME_SET = "<gray>Home <yellow>{name}</yellow><gray> has been set.";
        public static String HOME_DELETED = "<gray>Home <yellow>{name}</yellow><gray> was deleted.";
        public static String HOME_NOT_FOUND = "<red>That home does not exist.";
        public static String HOME_LIMIT = "<red>You have reached your home limit.";
        public static String HOME_EMPTY = "<gray>You do not have any homes yet.";
        public static String WARP_SET = "<gray>Warp <yellow>{name}</yellow><gray> has been set.";
        public static String WARP_DELETED = "<gray>Warp <yellow>{name}</yellow><gray> was deleted.";
        public static String WARP_NOT_FOUND = "<red>That warp does not exist.";
        public static String WARP_EMPTY = "<gray>No warps have been created yet.";
        public static String SPAWN_SET = "<gray>The network spawn was set here.";
        public static String SPAWN_NOT_SET = "<red>The network spawn has not been set yet.";
        public static String TELEPORT_START = "<gray>Teleporting in <yellow>{seconds}</yellow>"
            + "<gray>s. Do not move.";
        public static String TELEPORT_DONE = "<gray>Teleported to <yellow>{name}</yellow><gray>.";
        public static String TELEPORT_CANCELLED = "<red>Teleport cancelled because you moved.";
        public static String DIFFERENT_SERVER = "<red>That location is saved on "
            + "<yellow>{server}</yellow><red>.";
        public static String HELP_HOME = "<gray>Use <yellow>/home [name]</yellow>";
        public static String HELP_SETHOME = "<gray>Use <yellow>/sethome <name></yellow>";
        public static String HELP_DELHOME = "<gray>Use <yellow>/delhome <name></yellow>";
        public static String HELP_WARP = "<gray>Use <yellow>/warp <name></yellow>";
        public static String HELP_SETWARP = "<gray>Use <yellow>/setwarp <name></yellow>";
        public static String HELP_DELWARP = "<gray>Use <yellow>/delwarp <name></yellow>";
    }

    public TravelFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
