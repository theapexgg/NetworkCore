package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class PunishmentFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> BAN_ALIASES = List.of();
        public static List<String> TEMPBAN_ALIASES = List.of();
        public static List<String> UNBAN_ALIASES = List.of();
        public static List<String> MUTE_ALIASES = List.of();
        public static List<String> TEMPMUTE_ALIASES = List.of();
        public static List<String> UNMUTE_ALIASES = List.of();
        public static List<String> WARN_ALIASES = List.of();
        public static List<String> KICK_ALIASES = List.of();
        public static List<String> BLACKLIST_ALIASES = List.of();
        public static List<String> UNBLACKLIST_ALIASES = List.of();
        public static List<String> HISTORY_ALIASES = List.of();
        public static List<String> PUNISHMENTS_ALIASES = List.of("banlist", "activelist");
        public static List<String> PUNISH_ALIASES = List.of();
        public static List<String> STAFFHISTORY_ALIASES = List.of();

        public static String BAN_PERMISSION = "networkcore.punishment.ban";
        public static String TEMPBAN_PERMISSION = "networkcore.punishment.tempban";
        public static String UNBAN_PERMISSION = "networkcore.punishment.unban";
        public static String MUTE_PERMISSION = "networkcore.punishment.mute";
        public static String TEMPMUTE_PERMISSION = "networkcore.punishment.tempmute";
        public static String UNMUTE_PERMISSION = "networkcore.punishment.unmute";
        public static String WARN_PERMISSION = "networkcore.punishment.warn";
        public static String KICK_PERMISSION = "networkcore.punishment.kick";
        public static String BLACKLIST_PERMISSION = "networkcore.punishment.blacklist";
        public static String UNBLACKLIST_PERMISSION = "networkcore.punishment.unblacklist";
        public static String HISTORY_PERMISSION = "networkcore.punishment.history";
        public static String PUNISHMENTS_PERMISSION = "networkcore.punishment.history";
        public static String PUNISH_PERMISSION = "networkcore.punishment.gui";
        public static String STAFFHISTORY_PERMISSION = "networkcore.punishment.staffhistory";
    }

    public static class POLICY {
        public static String DEFAULT_BAN_DURATION = "permanent";
        public static String DEFAULT_MUTE_DURATION = "1d";
        public static String MAX_TEMPORARY_DURATION = "365d";
        public static int REASON_MIN_LENGTH = 3;
        public static int REASON_MAX_LENGTH = 160;
        public static int HISTORY_LIMIT = 10;
        public static boolean BLOCK_CHAT_WHEN_MUTED = true;
        public static boolean BLOCK_PRIVATE_MESSAGES_WHEN_MUTED = true;
        public static boolean ENFORCE_LOGIN_BANS = true;
        public static boolean ENFORCE_IP_BLACKLIST = true;
        public static List<String> ONLINE_BAN_JAIL_COMMANDS = List.of();
        public static String BAN_SCOPE_MODE = "GLOBAL";
        public static List<String> BAN_ENFORCED_SERVERS = List.of();
        public static List<String> BAN_EXEMPT_SERVERS = List.of("lobby", "hub");
    }

    public static class REASONS {
        public static List<String> ENTRIES = List.of(
            "BAN|Cheating|30d|Using unfair client modifications",
            "BAN|Exploiting|14d|Abusing server bugs or unsafe exploits",
            "BAN|Chargeback|permanent|Payment abuse or chargeback",
            "MUTE|Toxicity|1d|Toxic or disrespectful chat behavior",
            "MUTE|Spam|2h|Repeated spam or advertising",
            "MUTE|Discrimination|7d|Discriminatory or hateful language",
            "WARN|Minor Toxicity|permanent|Light rule violation warning",
            "WARN|Gameplay Warning|permanent|Gameplay rule reminder",
            "KICK|Flooding|permanent|Flooding chat or commands",
            "KICK|Reconnect|permanent|Administrative reconnect request"
        );
    }

    public static class LADDERS {
        public static List<String> BAN = List.of(
            "Cheating|1d,3d,7d,14d,perm",
            "Exploiting|3d,7d,14d,perm",
            "Refusing SS|7d,14d,perm",
            "Botting|perm",
            "Chargeback|perm",
            "Advertising|perm",
            "Staff Disrespect|6h,1d"
        );
        public static List<String> MUTE = List.of(
            "Toxicity|30m,6h,12h,3d",
            "Spamming|15m,1h,6h"
        );
        public static List<String> BAN_TEMPLATES = List.of("Manual|7d");
        public static List<String> MUTE_TEMPLATES = List.of("Manual|1h");
    }

    public static class GUI {
        public static String PUNISH_TITLE = "<dark_gray>Punish: <white>{player}</white>";
        public static String HISTORY_TITLE = "<gold>"
            + "<bold>NetworkCore</bold></gold> "
            + "<gray>|</gray> <dark_gray>History {player}</dark_gray>";
        public static String STAFF_HISTORY_TITLE = "<gold>"
            + "<bold>NetworkCore</bold></gold> "
            + "<gray>|</gray> <dark_gray>Staff History</dark_gray>";
        public static String BORDER_MATERIAL = "BLACK_STAINED_GLASS_PANE";
        public static String PREVIOUS_MATERIAL = "ARROW";
        public static String NEXT_MATERIAL = "ARROW";
        public static String BACK_MATERIAL = "OAK_DOOR";
        public static String EMPTY_MATERIAL = "GRAY_DYE";
        public static String CATEGORY_MATERIAL = "BOOK";
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to this action.";
        public static String INVALID_ARGUMENT = "<red>Missing command details. "
            + "<gray>Use the example below.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player was not found. "
            + "<gray>They must be online once or saved in history.</gray>";
        public static String ERROR = "<red>Something went wrong while processing that action. "
            + "<gray>Check console if this keeps happening.</gray>";
        public static String INVALID_DURATION = "<red>Invalid duration. "
            + "<gray>Use <yellow>10m</yellow>, <yellow>1h</yellow>, "
            + "<yellow>7d</yellow>, <yellow>30d</yellow>, or <yellow>permanent</yellow>.";
        public static String INVALID_REASON = "<red>Please enter a clear reason. "
            + "<gray>Example: <yellow>Reach hacks in ranked match</yellow>.</gray>";
        public static String ALREADY_ACTIVE = "<yellow>That target already has an active {type}. "
            + "<gray>Open <white>/history</white> to review or revoke it first.</gray>";
        public static String NOT_ACTIVE = "<yellow>No active {type} was found for that target.";
        public static String BAN_CREATED = "<gray>Network ban issued for "
            + "<yellow>{player}</yellow> <dark_gray>•</dark_gray> "
            + "<gray>Duration: <yellow>{duration}</yellow> <dark_gray>•</dark_gray> "
            + "<gray>Reason: <white>{reason}</white><gray>.";
        public static String MUTE_CREATED = "<gray>Network mute issued for "
            + "<yellow>{player}</yellow> <dark_gray>•</dark_gray> "
            + "<gray>Duration: <yellow>{duration}</yellow> <dark_gray>•</dark_gray> "
            + "<gray>Reason: <white>{reason}</white><gray>.";
        public static String WARN_CREATED = "<gray>Warning issued to "
            + "<yellow>{player}</yellow><gray>: <white>{reason}</white><gray>.";
        public static String KICK_CREATED = "<gray>Kicked <yellow>{player}</yellow><gray>: "
            + "<white>{reason}</white><gray>.";
        public static String BLACKLIST_CREATED = "<gray>Network blacklist created for "
            + "<yellow>{target}</yellow><gray>.";
        public static String PUNISHMENT_REVOKED = "<gray>Revoked the active "
            + "<yellow>{type}</yellow> for <yellow>{target}</yellow><gray>.";
        public static String MUTED_CHAT = "<red>You are muted. "
            + "<gray>Duration: <yellow>{duration}</yellow> "
            + "<dark_gray>•</dark_gray> Reason: <white>{reason}</white></gray>";
        public static String BANNED_LOGIN = "<red>You are banned from this network.\n"
            + "<gray>Reason: <white>{reason}</white>\n<gray>Expires: <yellow>{expiry}</yellow>";
        public static String BLACKLISTED_LOGIN = "<red>You are blacklisted from this network.";
        public static String HISTORY_HEADER = "<gray>Punishment history for "
            + "<yellow>{player}</yellow><gray>:";
        public static String HISTORY_ENTRY = "<dark_gray>• <yellow>{type}</yellow> "
            + "<gray>{status}</gray> <dark_gray>-</dark_gray> "
            + "<white>{reason}</white> <dark_gray>({date})";
        public static String HISTORY_EMPTY = "<gray>No punishment history was found for "
            + "<yellow>{player}</yellow><gray>.";
        public static String HELP_BAN = "<gray>Use <yellow>/ban <player></yellow> for the ladder, "
            + "or <yellow>/ban <player> <time> [reason]</yellow>.";
        public static String HELP_TEMPBAN = "<gray>Use <yellow>/tempban <player> "
            + "<time> [reason]</yellow>.";
        public static String HELP_UNBAN = "<gray>Use <yellow>/unban <player> [reason]</yellow>.";
        public static String HELP_MUTE = "<gray>Use <yellow>/mute <player></yellow> for the ladder, "
            + "or <yellow>/mute <player> <time> [reason]</yellow>.";
        public static String HELP_TEMPMUTE = "<gray>Use <yellow>/tempmute <player> "
            + "<time> [reason]</yellow>.";
        public static String HELP_UNMUTE = "<gray>Use <yellow>/unmute <player> [reason]</yellow>.";
        public static String HELP_WARN = "<gray>Use <yellow>/warn <player> [reason]</yellow>.";
        public static String HELP_KICK = "<gray>Use <yellow>/kick <player> [reason]</yellow>.";
        public static String HELP_BLACKLIST = "<gray>Use <yellow>/blacklist <player|ip> "
            + "[reason]</yellow>.";
        public static String HELP_UNBLACKLIST = "<gray>Use <yellow>/unblacklist <player|ip> "
            + "[reason]</yellow>.";
        public static String HELP_HISTORY = "<gray>Use <yellow>/history <player></yellow>.";
        public static String HELP_PUNISH = "<gray>Use <yellow>/punish <player></yellow>.";
        public static String HELP_STAFFHISTORY = "<gray>Use <yellow>/staffhistory "
            + "<staff></yellow>.";
        public static String GUI_OPENED = "<gray>Opening <yellow>{menu}</yellow><gray> for "
            + "<yellow>{player}</yellow><gray>.";
        public static String GUI_CONSOLE_UNAVAILABLE = "<red>This view is GUI based. "
            + "<gray>Use it in game as a player.</gray>";
    }

    public PunishmentFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
