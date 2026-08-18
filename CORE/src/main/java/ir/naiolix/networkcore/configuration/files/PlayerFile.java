package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class PlayerFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> HUB_ALIASES = List.of();
        public static List<String> LOBBY_ALIASES = List.of();
        public static List<String> SERVER_ALIASES = List.of();
        public static List<String> FIND_ALIASES = List.of();
        public static List<String> SEEN_ALIASES = List.of();
        public static List<String> PING_ALIASES = List.of();

        public static String HUB_PERMISSION = "";
        public static String LOBBY_PERMISSION = "";
        public static String SERVER_PERMISSION = "networkcore.command.server";
        public static String FIND_PERMISSION = "";
        public static String SEEN_PERMISSION = "";
        public static String PING_PERMISSION = "";
    }

    public static class NETWORK {
        public static String HUB_SERVER = "lobby";
        public static List<String> KNOWN_SERVERS = List.of();
        public static List<String> SERVER_DISPLAY_NAMES = List.of();
        public static List<String> HIDDEN_SERVERS = List.of("dev");
        public static String HIDDEN_BYPASS_PERMISSION = "networkcore.server.hidden";
        public static int HEARTBEAT_INTERVAL_MS = 5000;
        public static int STALE_SERVER_AFTER_MS = 15000;
        public static int PLAYER_CACHE_TTL_MS = 90000;
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to this command.";
        public static String INVALID_ARGUMENT = "<red>Missing command details. "
            + "<gray>Use the example below.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player is not online "
            + "or saved in history yet.";
        public static String ERROR = "<red>NetworkCore could not complete that command.";
        public static String TRANSFER_REQUESTED = "<gray>Sending you to "
            + "<yellow>{server}</yellow><gray>...";
        public static String TRANSFER_DENIED = "<red>You cannot access that server.";
        public static String SERVER_UNKNOWN = "<red>That server is not online "
            + "or registered with Velocity yet.";
        public static String SERVER_CURRENT = "<gray>You are already on "
            + "<yellow>{server}</yellow><gray>.";
        public static String FIND_ONLINE = "<yellow>{player}</yellow> "
            + "<gray>is online on</gray> <yellow>{server}</yellow><gray>.";
        public static String FIND_OFFLINE = "<yellow>{player}</yellow> "
            + "<gray>is not online right now.";
        public static String SEEN_ONLINE = "<yellow>{player}</yellow> "
            + "<gray>is online on</gray> <yellow>{server}</yellow><gray>. "
            + "Last login: <yellow>{login}</yellow>.";
        public static String SEEN_OFFLINE = "<yellow>{player}</yellow> "
            + "<gray>was last seen on</gray> <yellow>{server}</yellow><gray>. "
            + "Last logout: <yellow>{logout}</yellow>.";
        public static String PING = "<gray>Your ping is <yellow>{ping}ms</yellow><gray>.";
        public static String HELP_HUB = "<gray>Use <yellow>/hub</yellow>";
        public static String HELP_SERVER = "<gray>Use <yellow>/server <server></yellow>";
        public static String HELP_FIND = "<gray>Use <yellow>/find <player></yellow>";
        public static String HELP_SEEN = "<gray>Use <yellow>/seen <player></yellow>";
        public static String HELP_PING = "<gray>Use <yellow>/ping</yellow>";
    }

    public PlayerFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
