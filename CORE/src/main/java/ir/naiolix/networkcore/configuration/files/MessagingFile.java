package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class MessagingFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> MSG_ALIASES = List.of("tell", "w");
        public static List<String> REPLY_ALIASES = List.of("r");
        public static List<String> IGNORE_ALIASES = List.of();
        public static List<String> IGNORELIST_ALIASES = List.of();

        public static String MSG_PERMISSION = "";
        public static String REPLY_PERMISSION = "";
        public static String IGNORE_PERMISSION = "";
        public static String IGNORELIST_PERMISSION = "";
    }

    public static class PRIVATE_MESSAGES {
        public static int RATE_LIMIT_MS = 1200;
        public static int MAX_MESSAGE_LENGTH = 256;
        public static boolean BLOCK_SELF_MESSAGE = true;
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to private messaging.";
        public static String INVALID_ARGUMENT = "<red>Missing message details. "
            + "<gray>Use the example below.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player is not online on the network.";
        public static String ERROR = "<red>NetworkCore could not send that message.";
        public static String EMPTY_MESSAGE = "<red>Your message cannot be empty.";
        public static String SELF_MESSAGE = "<red>You cannot message yourself.";
        public static String RATE_LIMITED = "<red>You are messaging too fast. "
            + "<gray>Please slow down.</gray>";
        public static String MUTED = "<red>You cannot send private messages while muted.";
        public static String TARGET_VANISHED = "<red>That player is not available.";
        public static String TARGET_IGNORING = "<red>That player is ignoring your messages.";
        public static String NO_REPLY_TARGET = "<red>You do not have anyone to reply to yet.";
        public static String IGNORE_ADDED = "<gray>You are now ignoring "
            + "<yellow>{player}</yellow><gray>.";
        public static String IGNORE_REMOVED = "<gray>You are no longer ignoring "
            + "<yellow>{player}</yellow><gray>.";
        public static String IGNORE_EMPTY = "<gray>You are not ignoring anyone.";
        public static String IGNORE_LIST_HEADER = "<gray>Ignored players: "
            + "<yellow>{players}</yellow><gray>.";
        public static String PRIVATE_SENT = "<dark_gray>[<yellow>To {target}</yellow>"
            + "<dark_gray>] <white>{message}</white>";
        public static String PRIVATE_RECEIVED = "<dark_gray>[<yellow>From {sender}</yellow>"
            + "<dark_gray>] <white>{message}</white>";
        public static String HELP_MSG = "<gray>Use <yellow>/msg <player> <message></yellow>";
        public static String HELP_REPLY = "<gray>Use <yellow>/reply <message></yellow>";
        public static String HELP_IGNORE = "<gray>Use <yellow>/ignore <player></yellow>";
        public static String HELP_IGNORELIST = "<gray>Use <yellow>/ignorelist</yellow>";
    }

    public MessagingFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
