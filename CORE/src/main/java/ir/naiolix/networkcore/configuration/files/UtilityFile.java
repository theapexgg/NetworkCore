package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class UtilityFile extends StaticConfig {

    public static class COMMANDS {
        public static boolean FLY_ENABLED = true;
        public static boolean GOD_ENABLED = true;
        public static boolean HEAL_ENABLED = true;
        public static boolean FEED_ENABLED = true;
        public static boolean GAMEMODE_ENABLED = true;
        public static boolean GMC_ENABLED = true;
        public static boolean GMS_ENABLED = true;
        public static boolean GMA_ENABLED = true;
        public static boolean GMSP_ENABLED = true;
        public static boolean SPEED_ENABLED = true;
        public static boolean FLY_SPEED_ENABLED = true;
        public static boolean WALK_SPEED_ENABLED = true;
        public static boolean WORKBENCH_ENABLED = true;
        public static boolean ENDERCHEST_ENABLED = true;
        public static boolean HAT_ENABLED = true;
        public static boolean CLEAR_INVENTORY_ENABLED = true;
        public static boolean REPAIR_ENABLED = true;
        public static boolean TELEPORT_ENABLED = true;
        public static boolean TELEPORT_HERE_ENABLED = true;
        public static boolean TOP_ENABLED = true;
        public static boolean DAY_ENABLED = true;
        public static boolean NIGHT_ENABLED = true;
        public static boolean TIME_ENABLED = true;
        public static boolean WEATHER_ENABLED = true;
        public static boolean SPAWN_ENABLED = true;
        public static boolean SET_SPAWN_ENABLED = true;
        public static boolean BACK_ENABLED = true;
        public static boolean NEAR_ENABLED = true;
        public static boolean WHOIS_ENABLED = true;
        public static boolean LIST_ENABLED = true;
        public static boolean AFK_ENABLED = true;
        public static boolean SUICIDE_ENABLED = true;
        public static boolean PERSONAL_TIME_ENABLED = true;
        public static boolean PERSONAL_WEATHER_ENABLED = true;
        public static boolean REAL_NAME_ENABLED = true;
        public static boolean NICK_ENABLED = true;
        public static boolean NICK_OFF_ENABLED = true;
        public static boolean INVSEE_ENABLED = true;
        public static boolean VANISH_ENABLED = true;
        public static boolean DISGUISE_ENABLED = true;
        public static boolean EXTINGUISH_ENABLED = true;
        public static boolean BURN_ENABLED = true;
        public static boolean GIVE_ENABLED = true;
        public static boolean ITEM_ENABLED = true;
        public static boolean MORE_ENABLED = true;
        public static boolean ENCHANT_ENABLED = true;
        public static boolean EXP_ENABLED = true;
        public static boolean JOIN_NOTIFY_ENABLED = true;

        public static List<String> FLY_ALIASES = List.of();
        public static List<String> GOD_ALIASES = List.of();
        public static List<String> HEAL_ALIASES = List.of();
        public static List<String> FEED_ALIASES = List.of();
        public static List<String> GAMEMODE_ALIASES = List.of("gm");
        public static List<String> GMS_ALIASES = List.of();
        public static List<String> GMC_ALIASES = List.of();
        public static List<String> GMA_ALIASES = List.of();
        public static List<String> GMSP_ALIASES = List.of();
        public static List<String> SPEED_ALIASES = List.of();
        public static List<String> FLY_SPEED_ALIASES = List.of();
        public static List<String> WALK_SPEED_ALIASES = List.of();
        public static List<String> WORKBENCH_ALIASES = List.of("craft", "wb");
        public static List<String> ENDERCHEST_ALIASES = List.of("ec", "endersee");
        public static List<String> HAT_ALIASES = List.of();
        public static List<String> CLEAR_INVENTORY_ALIASES = List.of("ci", "clear");
        public static List<String> REPAIR_ALIASES = List.of("fix");
        public static List<String> TELEPORT_ALIASES = List.of("teleport");
        public static List<String> TELEPORT_HERE_ALIASES = List.of("s");
        public static List<String> TOP_ALIASES = List.of();
        public static List<String> DAY_ALIASES = List.of();
        public static List<String> NIGHT_ALIASES = List.of();
        public static List<String> TIME_ALIASES = List.of();
        public static List<String> WEATHER_ALIASES = List.of();
        public static List<String> SPAWN_ALIASES = List.of();
        public static List<String> SET_SPAWN_ALIASES = List.of();
        public static List<String> BACK_ALIASES = List.of();
        public static List<String> NEAR_ALIASES = List.of();
        public static List<String> WHOIS_ALIASES = List.of("seeninfo");
        public static List<String> LIST_ALIASES = List.of("online", "who");
        public static List<String> AFK_ALIASES = List.of("away");
        public static List<String> SUICIDE_ALIASES = List.of("killme");
        public static List<String> PERSONAL_TIME_ALIASES = List.of("ptime");
        public static List<String> PERSONAL_WEATHER_ALIASES = List.of("pweather");
        public static List<String> REAL_NAME_ALIASES = List.of();
        public static List<String> NICK_ALIASES = List.of("nickname");
        public static List<String> NICK_OFF_ALIASES = List.of("nickreset");
        public static List<String> INVSEE_ALIASES = List.of("inv", "inventorysee");
        public static List<String> VANISH_ALIASES = List.of("v");
        public static List<String> DISGUISE_ALIASES = List.of("undisguise");
        public static List<String> EXTINGUISH_ALIASES = List.of("ext");
        public static List<String> BURN_ALIASES = List.of();
        public static List<String> GIVE_ALIASES = List.of();
        public static List<String> ITEM_ALIASES = List.of("i");
        public static List<String> MORE_ALIASES = List.of("stack");
        public static List<String> ENCHANT_ALIASES = List.of("enchanting");
        public static List<String> EXP_ALIASES = List.of("xp");
        public static List<String> JOIN_NOTIFY_ALIASES = List.of("jn", "connectionnotify");

        public static String FLY_PERMISSION = "networkcore.utility.fly";
        public static String GOD_PERMISSION = "networkcore.utility.god";
        public static String HEAL_PERMISSION = "networkcore.utility.heal";
        public static String FEED_PERMISSION = "networkcore.utility.feed";
        public static String GAMEMODE_PERMISSION = "networkcore.utility.gamemode";
        public static String GMS_PERMISSION = "networkcore.utility.gamemode.survival";
        public static String GMC_PERMISSION = "networkcore.utility.gamemode.creative";
        public static String GMA_PERMISSION = "networkcore.utility.gamemode.adventure";
        public static String GMSP_PERMISSION = "networkcore.utility.gamemode.spectator";
        public static String SPEED_PERMISSION = "networkcore.utility.speed";
        public static String FLY_SPEED_PERMISSION = "networkcore.utility.flyspeed";
        public static String WALK_SPEED_PERMISSION = "networkcore.utility.walkspeed";
        public static String WORKBENCH_PERMISSION = "networkcore.utility.workbench";
        public static String ENDERCHEST_PERMISSION = "networkcore.utility.enderchest";
        public static String HAT_PERMISSION = "networkcore.utility.hat";
        public static String CLEAR_INVENTORY_PERMISSION = "networkcore.utility.clearinventory";
        public static String REPAIR_PERMISSION = "networkcore.utility.repair";
        public static String TELEPORT_PERMISSION = "networkcore.utility.teleport";
        public static String TELEPORT_HERE_PERMISSION = "networkcore.utility.tphere";
        public static String TOP_PERMISSION = "networkcore.utility.top";
        public static String DAY_PERMISSION = "networkcore.utility.time.day";
        public static String NIGHT_PERMISSION = "networkcore.utility.time.night";
        public static String TIME_PERMISSION = "networkcore.utility.time";
        public static String WEATHER_PERMISSION = "networkcore.utility.weather";
        public static String SPAWN_PERMISSION = "networkcore.utility.spawn";
        public static String SET_SPAWN_PERMISSION = "networkcore.utility.setspawn";
        public static String BACK_PERMISSION = "networkcore.utility.back";
        public static String NEAR_PERMISSION = "networkcore.utility.near";
        public static String WHOIS_PERMISSION = "networkcore.utility.whois";
        public static String LIST_PERMISSION = "networkcore.utility.list";
        public static String AFK_PERMISSION = "networkcore.utility.afk";
        public static String SUICIDE_PERMISSION = "networkcore.utility.suicide";
        public static String PERSONAL_TIME_PERMISSION = "networkcore.utility.ptime";
        public static String PERSONAL_WEATHER_PERMISSION = "networkcore.utility.pweather";
        public static String REAL_NAME_PERMISSION = "networkcore.utility.realname";
        public static String NICK_PERMISSION = "networkcore.utility.nick";
        public static String NICK_OFF_PERMISSION = "networkcore.utility.nickoff";
        public static String INVSEE_PERMISSION = "networkcore.utility.invsee";
        public static String VANISH_PERMISSION = "networkcore.vanish.use";
        public static String DISGUISE_PERMISSION = "networkcore.disguise.use";
        public static String EXTINGUISH_PERMISSION = "networkcore.utility.extinguish";
        public static String BURN_PERMISSION = "networkcore.utility.burn";
        public static String GIVE_PERMISSION = "networkcore.utility.give";
        public static String ITEM_PERMISSION = "networkcore.utility.item";
        public static String MORE_PERMISSION = "networkcore.utility.more";
        public static String ENCHANT_PERMISSION = "networkcore.utility.enchant";
        public static String EXP_PERMISSION = "networkcore.utility.exp";
        public static String JOIN_NOTIFY_PERMISSION = "networkcore.utility.joinnotify";
    }

    public static class POLICY {
        public static double NEAR_RADIUS = 100.0D;
        public static int TOP_EXTRA_Y = 1;
        public static boolean BACK_CAPTURE_TELEPORTS = true;
        public static boolean BACK_CAPTURE_DEATHS = true;
        public static boolean REPAIR_ALL_ARMOR = true;
        public static int MAX_SPEED = 10;
        public static int DEFAULT_BURN_SECONDS = 10;
        public static int MAX_GIVE_AMOUNT = 2304;
        public static int MAX_EXP_LEVEL_CHANGE = 10000;
    }

    public static class MESSAGES {
        public static String ONLY_PLAYER = "<red>This utility command is only available in-game.";
        public static String NO_PERMISSION = "<red>You do not have access to that utility.";
        public static String INVALID_ARGUMENT = "<red>That command is missing details. "
            + "<gray>Use the format below.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player is not online on this server.";
        public static String COMMAND_DISABLED = "<red>That utility command is disabled.";
        public static String ERROR = "<red>NetworkCore could not run that utility.";
        public static String FLY_ENABLED = "<gray>Flight enabled for "
            + "<yellow>{player}</yellow><gray>.";
        public static String FLY_DISABLED = "<gray>Flight disabled for "
            + "<yellow>{player}</yellow><gray>.";
        public static String GOD_ENABLED = "<gray>God mode enabled for "
            + "<yellow>{player}</yellow><gray>.";
        public static String GOD_DISABLED = "<gray>God mode disabled for "
            + "<yellow>{player}</yellow><gray>.";
        public static String HEALED = "<gray>Healed <yellow>{player}</yellow><gray>.";
        public static String FED = "<gray>Fed <yellow>{player}</yellow><gray>.";
        public static String GAMEMODE = "<gray>Set <yellow>{player}</yellow><gray> to "
            + "<yellow>{mode}</yellow><gray>.";
        public static String SPEED = "<gray>Set <yellow>{player}</yellow><gray>'s "
            + "<yellow>{type}</yellow><gray> speed to <yellow>{speed}</yellow><gray>.";
        public static String WORKBENCH = "<gray>Opening workbench.";
        public static String ENDERCHEST = "<gray>Opening ender chest for "
            + "<yellow>{player}</yellow><gray>.";
        public static String HAT = "<gray>Your held item is now your hat.";
        public static String HAT_EMPTY = "<red>Hold an item first.";
        public static String CLEARED = "<gray>Cleared inventory for "
            + "<yellow>{player}</yellow><gray>.";
        public static String REPAIRED = "<gray>Repaired <yellow>{mode}</yellow><gray>.";
        public static String NOTHING_TO_REPAIR = "<red>There is nothing repairable there.";
        public static String TELEPORTED = "<gray>Teleported <yellow>{player}</yellow><gray>.";
        public static String TOP = "<gray>Teleported you to the highest safe block.";
        public static String TIME = "<gray>Set time in <yellow>{world}</yellow><gray> to "
            + "<yellow>{time}</yellow><gray>.";
        public static String WEATHER = "<gray>Set weather in <yellow>{world}</yellow><gray> to "
            + "<yellow>{weather}</yellow><gray>.";
        public static String SPAWN_SET = "<gray>Set spawn for <yellow>{world}</yellow><gray>.";
        public static String SPAWN = "<gray>Teleported to spawn.";
        public static String BACK_SAVED = "<gray>Saved your previous location.";
        public static String BACK_NONE = "<red>No previous location is stored.";
        public static String BACK = "<gray>Teleported to your previous location.";
        public static String NEAR_EMPTY = "<gray>No nearby players within "
            + "<yellow>{radius}</yellow><gray> blocks.";
        public static String NEAR_LIST = "<gray>Nearby players: <yellow>{players}</yellow><gray>.";
        public static String WHOIS = "<yellow>{player}</yellow><gray>: health "
            + "<yellow>{health}</yellow>"
            + "<gray>, food <yellow>{food}</yellow><gray>, world <yellow>{world}</yellow>"
            + "<gray>, game mode <yellow>{mode}</yellow><gray>.";
        public static String LIST = "<gray>Online players (<yellow>{count}</yellow><gray>): "
            + "<yellow>{players}</yellow><gray>.";
        public static String AFK_ENABLED = "<yellow>{player}</yellow><gray> is now AFK.";
        public static String AFK_DISABLED = "<yellow>{player}</yellow><gray> is no longer AFK.";
        public static String SUICIDE = "<gray>You ended your life.";
        public static String PERSONAL_TIME = "<gray>Your personal time is now "
            + "<yellow>{time}</yellow><gray>.";
        public static String PERSONAL_TIME_RESET = "<gray>Your personal time was reset.";
        public static String PERSONAL_WEATHER = "<gray>Your personal weather is now "
            + "<yellow>{weather}</yellow><gray>.";
        public static String PERSONAL_WEATHER_RESET = "<gray>Your personal weather was reset.";
        public static String REAL_NAME = "<yellow>{query}</yellow><gray> is "
            + "<yellow>{player}</yellow><gray>.";
        public static String NICK_SET = "<gray>Nickname set to <yellow>{nick}</yellow><gray>.";
        public static String NICK_RESET = "<gray>Nickname reset for "
            + "<yellow>{player}</yellow><gray>.";
        public static String INVSEE = "<gray>Opening inventory for "
            + "<yellow>{player}</yellow><gray>.";
        public static String VANISH_ENABLED_MESSAGE = "<gray>You are now "
            + "<yellow>vanished</yellow><gray>.";
        public static String VANISH_DISABLED_MESSAGE = "<gray>You are now "
            + "<yellow>visible</yellow><gray>.";
        public static String DISGUISE_SET = "<gray>You are now disguised as "
            + "<yellow>{name}</yellow><gray>.";
        public static String DISGUISE_RESET = "<gray>Your disguise was reset.";
        public static String EXTINGUISHED = "<gray>Extinguished <yellow>{player}</yellow><gray>.";
        public static String BURNED = "<gray>Burning <yellow>{player}</yellow><gray> for "
            + "<yellow>{seconds}</yellow><gray> seconds.";
        public static String INVALID_NUMBER = "<red>That number is not valid.";
        public static String INVALID_ITEM = "<red>That material or item is not valid.";
        public static String GIVEN = "<gray>Gave <yellow>{amount}x {item}</yellow><gray> to "
            + "<yellow>{player}</yellow><gray>.";
        public static String MORE = "<gray>Filled the held stack to "
            + "<yellow>{amount}</yellow><gray>.";
        public static String ENCHANTED = "<gray>Applied <yellow>{enchant}</yellow> "
            + "<yellow>{level}</yellow><gray> to your held item.";
        public static String EXP = "<gray>Changed <yellow>{player}</yellow><gray>'s levels by "
            + "<yellow>{amount}</yellow><gray>.";
        public static String HELP_FLY = "<gray>Use <yellow>/fly [player] [on|off]</yellow>";
        public static String HELP_GOD = "<gray>Use <yellow>/god [player] [on|off]</yellow>";
        public static String HELP_HEAL = "<gray>Use <yellow>/heal [player]</yellow>";
        public static String HELP_FEED = "<gray>Use <yellow>/feed [player]</yellow>";
        public static String HELP_GAMEMODE = "<gray>Use <yellow>/gamemode <mode> "
            + "[player]</yellow>.";
        public static String HELP_SPEED = "<gray>Use <yellow>/speed <1-10> [player]</yellow>";
        public static String HELP_FLY_SPEED = "<gray>Use <yellow>/flyspeed <1-10> "
            + "[player]</yellow>.";
        public static String HELP_WALK_SPEED = "<gray>Use <yellow>/walkspeed <1-10> "
            + "[player]</yellow>.";
        public static String HELP_REPAIR = "<gray>Use <yellow>/repair [hand|all]</yellow>";
        public static String HELP_TP = "<gray>Use <yellow>/tp <player> [target]</yellow>";
        public static String HELP_TPHERE = "<gray>Use <yellow>/tphere <player></yellow>";
        public static String HELP_TIME = "<gray>Use <yellow>/time <day|night|ticks></yellow>";
        public static String HELP_WEATHER = "<gray>Use <yellow>/weather "
            + "<clear|rain|storm></yellow>.";
        public static String HELP_AFK = "<gray>Use <yellow>/afk</yellow>";
        public static String HELP_PTIME = "<gray>Use <yellow>/ptime "
            + "<day|night|noon|midnight|reset|ticks></yellow>.";
        public static String HELP_PWEATHER = "<gray>Use <yellow>/pweather "
            + "<clear|rain|reset></yellow>.";
        public static String HELP_REALNAME = "<gray>Use <yellow>/realname <nickname></yellow>";
        public static String HELP_NICK = "<gray>Use <yellow>/nick <nickname></yellow>";
        public static String HELP_INVSEE = "<gray>Use <yellow>/invsee <player></yellow>";
        public static String HELP_VANISH = "<gray>Use <yellow>/vanish [panel|list]</yellow>";
        public static String HELP_DISGUISE = "<yellow>/disguise</yellow> <gray>panel</gray> "
            + "<dark_gray>|</dark_gray> <yellow>/disguise <name> [rank]</yellow> "
            + "<dark_gray>|</dark_gray> <yellow>/disguise player <player> <name> [rank]</yellow> "
            + "<dark_gray>|</dark_gray> <yellow>/disguise rank <rank></yellow>";
        public static String HELP_BURN = "<gray>Use <yellow>/burn <player> [seconds]</yellow>";
        public static String HELP_GIVE = "<gray>Use <yellow>/give <player> <material> "
            + "[amount]</yellow>.";
        public static String HELP_ITEM = "<gray>Use <yellow>/item <material> [amount]</yellow>";
        public static String HELP_ENCHANT = "<gray>Use <yellow>/enchant <enchantment> "
            + "[level]</yellow>.";
        public static String HELP_EXP = "<gray>Use <yellow>/exp <amount> [player]</yellow>";
        public static String JOIN_NOTIFY_ENABLED_MESSAGE = "<gray>Join and leave alerts are now "
            + "<yellow>enabled</yellow><gray>.";
        public static String JOIN_NOTIFY_DISABLED_MESSAGE = "<gray>Join and leave alerts are now "
            + "<yellow>disabled</yellow><gray>.";
        public static String HELP_JOIN_NOTIFY = "<gray>Use <yellow>/joinnotify</yellow>";
    }

    public UtilityFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
