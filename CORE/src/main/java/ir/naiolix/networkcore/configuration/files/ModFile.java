package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;
import java.util.List;

public final class ModFile extends StaticConfig {

    public static class COMMANDS {
        public static List<String> MOD_ALIASES = List.of("staffmode");
        public static List<String> FREEZE_ALIASES = List.of();
        public static List<String> UNFREEZE_ALIASES = List.of();
        public static List<String> INSPECT_ALIASES = List.of("invsee");

        public static String MOD_PERMISSION = "networkcore.mod.use";
        public static String FREEZE_PERMISSION = "networkcore.mod.freeze";
        public static String INSPECT_PERMISSION = "networkcore.mod.inspect";
    }

    public static class POLICY {
        public static boolean RESTORE_ON_QUIT = true;
        public static boolean CANCEL_DAMAGE = true;
        public static boolean CANCEL_DROPS = true;
        public static boolean CANCEL_INVENTORY_CLICK = true;
    }

    public static class ITEMS {
        public static int FREEZE_SLOT = 0;
        public static String FREEZE_MATERIAL = "PACKED_ICE";
        public static String FREEZE_NAME = "<gold>"
            + "<bold>Freeze Player</bold></gold>";
        public static List<String> FREEZE_LORE = List.of(
            "<gray>Right click to choose an online player."
        );

        public static int INSPECT_SLOT = 4;
        public static String INSPECT_MATERIAL = "SPYGLASS";
        public static String INSPECT_NAME = "<gold>"
            + "<bold>Inspect Player</bold></gold>";
        public static List<String> INSPECT_LORE = List.of(
            "<gray>Right click to choose an online player."
        );

        public static int EXIT_SLOT = 8;
        public static String EXIT_MATERIAL = "BARRIER";
        public static String EXIT_NAME = "<red>Exit Mod Mode</red>";
        public static List<String> EXIT_LORE = List.of(
            "<gray>Right click to restore your inventory."
        );
    }

    public static class MESSAGES {
        public static String NO_PERMISSION = "<red>You do not have access to staff mode.";
        public static String ONLY_PLAYER = "<red>This command can only be used in-game.";
        public static String INVALID_ARGUMENT = "<red>Invalid usage. <gray>Use "
            + "<yellow>/freeze <player></yellow> or "
            + "<yellow>/inspect <player></yellow>.</gray>";
        public static String PLAYER_NOT_FOUND = "<red>That player is not online on this server.";
        public static String MOD_ENABLED = "<gray>Staff mode <green>enabled</green>. "
            + "<gray>Your inventory was saved.</gray>";
        public static String MOD_DISABLED = "<gray>Staff mode <red>disabled</red>. "
            + "<gray>Your inventory was restored.</gray>";
        public static String MOD_ALREADY_DISABLED = "<red>You are not in staff mode.";
        public static String TARGET_FROZEN = "<gray>Frozen <yellow>{player}</yellow>.";
        public static String TARGET_UNFROZEN = "<gray>Unfrozen <yellow>{player}</yellow>.";
        public static String FROZEN = "<red>You are frozen. Wait for staff instructions.";
        public static String UNFROZEN = "<green>You are no longer frozen.";
        public static String FROZEN_MOVE = "<red>You cannot move while frozen.";
        public static String INSPECTED = "<gray>Inspecting <yellow>{player}</yellow>.";
        public static String SELECTOR_EMPTY = "<gray>No online players are available.";
        public static String SELECTOR_SEARCH = "<gray>Use <yellow>/{action} <player></yellow> "
            + "to search by name.";
        public static String HELP_MOD = "<gray>Use <yellow>/mod</yellow>";
        public static String HELP_FREEZE = "<gray>Use <yellow>/freeze <player></yellow>";
        public static String HELP_INSPECT = "<gray>Use <yellow>/inspect <player></yellow>";
    }

    public ModFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
