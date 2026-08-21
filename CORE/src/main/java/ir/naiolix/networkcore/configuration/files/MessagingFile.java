package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class MessagingFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> MSG_ALIASES = List.of("tell", "w", "pm", "m");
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
        /** Apex-style channel: gold bold PM + dark chevron (no NetworkCore theme prefix). */
        private static final String PM = "<gold><bold>PM</bold></gold> <dark_gray>»</dark_gray> ";

        public static String ONLY_PLAYER = PM + "<red>This command is only available in-game.";
        public static String NO_PERMISSION = PM + "<red>You do not have access to private messaging.";
        public static String INVALID_ARGUMENT = "<red>Usage: /msg <player> <message>";
        public static String PLAYER_NOT_FOUND = PM + "<red>{player}</red> <gray>is not online.";
        public static String ERROR = PM + "<red>Could not send that message.";
        public static String EMPTY_MESSAGE = PM + "<red>Your message cannot be empty.";
        public static String SELF_MESSAGE = PM + "<gray>You cannot message yourself.";
        public static String RATE_LIMITED = PM + "<red>You are messaging too fast — slow down.";
        public static String MUTED = PM + "<red>You cannot send private messages while muted.";
        public static String TARGET_VANISHED = PM + "<red>{player}</red> <gray>is not online.";
        public static String TARGET_IGNORING = PM + "<gray>That player has you <yellow>ignored</yellow><gray>.";
        public static String NO_REPLY_TARGET = PM
            + "<gray>You have no recent conversation to reply to.";
        public static String REPLY_TARGET_OFFLINE = PM + "<gray>That player is no longer online.";
        public static String IGNORE_ADDED = PM + "<gray>Now ignoring <white>{player}</white><gray>."
            + " They can no longer message you.";
        public static String IGNORE_REMOVED = PM + "<gray>No longer ignoring <white>{player}</white><gray>.";
        public static String IGNORE_EMPTY = PM + "<gray>You are not ignoring anyone.";
        public static String IGNORE_LIST_HEADER = PM + "<gray>Ignored: <yellow>{players}</yellow><gray>.";
        public static String PRIVATE_SENT = PM + "<gray>To </gray>{target}<dark_gray>: </dark_gray>"
            + "<gray>{message}</gray>";
        public static String PRIVATE_RECEIVED = PM + "<gray>From </gray>{sender}<dark_gray>: </dark_gray>"
            + "<white>{message}</white>";
        public static String HELP_MSG = "<red>Usage: /msg <player> <message>";
        public static String HELP_REPLY = "<red>Usage: /r <message>";
        public static String HELP_IGNORE = "<red>Usage: /ignore <player>";
        public static String HELP_IGNORELIST = "<red>Usage: /ignorelist";
    }

    public MessagingFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
