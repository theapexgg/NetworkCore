package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ChatFile extends StaticConfig {

    public static class COMMANDS {
        public static boolean CLEAR_CHAT_ENABLED = true;
        public static boolean CHAT_LOCK_ENABLED = true;
        public static boolean SLOW_CHAT_ENABLED = true;
        public static boolean CHAT_SPY_ENABLED = true;

        public static List<String> CLEAR_CHAT_ALIASES = List.of("cc");
        public static List<String> CHAT_LOCK_ALIASES = List.of("lockchat");
        public static List<String> SLOW_CHAT_ALIASES = List.of("chatdelay");
        public static List<String> CHAT_SPY_ALIASES = List.of("cspy");

        public static String CLEAR_CHAT_PERMISSION = "networkcore.chat.clear";
        public static String CHAT_LOCK_PERMISSION = "networkcore.chat.lock";
        public static String SLOW_CHAT_PERMISSION = "networkcore.chat.slow";
        public static String CHAT_SPY_PERMISSION = "networkcore.chat.spy";
    }

    public static class POLICY {
        public static boolean ENABLED = true;
        public static boolean GLOBAL_CHAT = false;
        public static boolean RECEIVE_NETWORK_CHAT = true;
        // Teams keeps Apex public-chat formatting; lock/slow/filter still run.
        // ApexCore presence also forces defer (node id does not have to start with "teams").
        public static List<String> DEFER_ON_SERVER_PREFIXES = List.of("teams");
        public static boolean USE_LUCKPERMS_PREFIX = true;
        public static boolean USE_LUCKPERMS_SUFFIX = true;
        public static boolean MENTION_HIGHLIGHT = true;
        public static boolean MENTION_SOUND = true;
        public static boolean BROADCAST_CHAT_LOCK = true;
        public static int MAX_MESSAGE_LENGTH = 256;
        public static int CHAT_COOLDOWN_MS = 800;
        public static int DEFAULT_SLOW_CHAT_SECONDS = 3;
        public static int CLEAR_CHAT_LINES = 80;
        public static String CHAT_BYPASS_PERMISSION = "networkcore.chat.bypass";
        public static String CHAT_LOCK_BYPASS_PERMISSION = "networkcore.chat.lock.bypass";
        public static String SLOW_CHAT_BYPASS_PERMISSION = "networkcore.chat.slow.bypass";
        public static String MENTION_SOUND_NAME = "ENTITY_EXPERIENCE_ORB_PICKUP";
        public static boolean ANTI_SWEAR_ENABLED = true;
        public static String ANTI_SWEAR_ACTION = "CENSOR";
        public static String ANTI_SWEAR_REPLACEMENT = "***";
        public static String ANTI_SWEAR_BYPASS_PERMISSION = "networkcore.chat.antiswear.bypass";
        public static List<String> BLOCKED_WORDS = List.of("fuck", "shit", "bitch");
    }

    public static class FORMAT {
        // Apex layout: optional tag, [level], LuckPerms rank, rank-colored name. No [server].
        public static String PUBLIC_CHAT = "{tag}<dark_gray>[</dark_gray>{level}<dark_gray>]</dark_gray> "
            + "{clantag}{prefix}{player}{suffix}<dark_gray> » </dark_gray>{message}";
        public static String SPY_CHAT = "<dark_gray>[<gold>Spy</gold><dark_gray>] "
            + "<yellow>{player}</yellow> <dark_gray>({server}) » </dark_gray>"
            + "<white>{message}</white>";
        public static String MENTION = "<yellow>{player}</yellow>";
        // Optional overrides; Apex tags.yml is loaded separately into the catalog.
        public static Map<String, String> TAG_DISPLAYS = new LinkedHashMap<>();
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This chat command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to that chat action.";
        public static String INVALID_ARGUMENT = "<red>That chat command is missing details. "
            + "<gray>Use the format below.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player is not online.";
        public static String COMMAND_DISABLED = "<red>That chat command is disabled.";
        public static String ERROR = "<red>Something went wrong while handling chat.";
        public static String EMPTY_MESSAGE = "<red>You cannot send an empty chat message.";
        public static String MUTED = "<red>You cannot chat while muted.";
        public static String SWEAR_BLOCKED = "<red>Please keep chat clean.";
        public static String RATE_LIMITED = "<red>Slow down before sending another chat message.";
        public static String CHAT_LOCKED = "<red>Public chat is currently locked.";
        public static String CHAT_LOCK_ENABLED = "<gray>Public chat has been "
            + "<yellow>locked</yellow>.";
        public static String CHAT_LOCK_DISABLED = "<gray>Public chat has been "
            + "<yellow>unlocked</yellow>.";
        public static String CHAT_CLEARED = "<gray>Public chat was cleared by "
            + "<yellow>{player}</yellow>.";
        public static String SLOW_CHAT_SET = "<gray>Public chat delay is now "
            + "<yellow>{seconds}s</yellow>.";
        public static String SLOW_CHAT_DISABLED = "<gray>Public chat delay has been disabled.";
        public static String SLOW_CHAT_WAIT = "<red>Please wait <yellow>{seconds}s</yellow> "
            + "before chatting.";
        public static String CHAT_SPY_ENABLED = "<gray>Chat spy has been <yellow>enabled</yellow>.";
        public static String CHAT_SPY_DISABLED = "<gray>Chat spy has been "
            + "<yellow>disabled</yellow>.";
        public static String HELP_CLEAR_CHAT = "<gray>Use <yellow>/clearchat</yellow>";
        public static String HELP_CHAT_LOCK = "<gray>Use <yellow>/chatlock [on|off]</yellow>";
        public static String HELP_SLOW_CHAT = "<gray>Use <yellow>/slowchat <seconds|off></yellow>.";
        public static String HELP_CHAT_SPY = "<gray>Use <yellow>/chatspy</yellow>";
    }

    public ChatFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
