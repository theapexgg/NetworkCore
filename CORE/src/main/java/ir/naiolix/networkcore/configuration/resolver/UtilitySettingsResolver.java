package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.UtilityFile;
import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandSettings;
import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandState;
import ir.naiolix.networkcore.configuration.settings.utility.UtilityMessages;
import ir.naiolix.networkcore.configuration.settings.utility.UtilityPolicySettings;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;

import java.util.Collection;
import java.util.List;

public final class UtilitySettingsResolver {

    public UtilitySettings resolve() {
        return new UtilitySettings(commands(), policy(), messages());
    }

    private UtilityCommandSettings commands() {
        return new UtilityCommandSettings(
            state(UtilityFile.COMMANDS.FLY_ENABLED, UtilityFile.COMMANDS.FLY_ALIASES,
                UtilityFile.COMMANDS.FLY_PERMISSION),
            state(UtilityFile.COMMANDS.GOD_ENABLED, UtilityFile.COMMANDS.GOD_ALIASES,
                UtilityFile.COMMANDS.GOD_PERMISSION),
            state(UtilityFile.COMMANDS.HEAL_ENABLED, UtilityFile.COMMANDS.HEAL_ALIASES,
                UtilityFile.COMMANDS.HEAL_PERMISSION),
            state(UtilityFile.COMMANDS.FEED_ENABLED, UtilityFile.COMMANDS.FEED_ALIASES,
                UtilityFile.COMMANDS.FEED_PERMISSION),
            state(UtilityFile.COMMANDS.GAMEMODE_ENABLED,
                UtilityFile.COMMANDS.GAMEMODE_ALIASES,
                UtilityFile.COMMANDS.GAMEMODE_PERMISSION),
            state(UtilityFile.COMMANDS.GMC_ENABLED, UtilityFile.COMMANDS.GMC_ALIASES,
                UtilityFile.COMMANDS.GMC_PERMISSION),
            state(UtilityFile.COMMANDS.GMS_ENABLED, UtilityFile.COMMANDS.GMS_ALIASES,
                UtilityFile.COMMANDS.GMS_PERMISSION),
            state(UtilityFile.COMMANDS.GMA_ENABLED, UtilityFile.COMMANDS.GMA_ALIASES,
                UtilityFile.COMMANDS.GMA_PERMISSION),
            state(UtilityFile.COMMANDS.GMSP_ENABLED, UtilityFile.COMMANDS.GMSP_ALIASES,
                UtilityFile.COMMANDS.GMSP_PERMISSION),
            state(UtilityFile.COMMANDS.SPEED_ENABLED, UtilityFile.COMMANDS.SPEED_ALIASES,
                UtilityFile.COMMANDS.SPEED_PERMISSION),
            state(UtilityFile.COMMANDS.FLY_SPEED_ENABLED,
                UtilityFile.COMMANDS.FLY_SPEED_ALIASES,
                UtilityFile.COMMANDS.FLY_SPEED_PERMISSION),
            state(UtilityFile.COMMANDS.WALK_SPEED_ENABLED,
                UtilityFile.COMMANDS.WALK_SPEED_ALIASES,
                UtilityFile.COMMANDS.WALK_SPEED_PERMISSION),
            state(UtilityFile.COMMANDS.WORKBENCH_ENABLED,
                UtilityFile.COMMANDS.WORKBENCH_ALIASES,
                UtilityFile.COMMANDS.WORKBENCH_PERMISSION),
            state(UtilityFile.COMMANDS.ENDERCHEST_ENABLED,
                UtilityFile.COMMANDS.ENDERCHEST_ALIASES,
                UtilityFile.COMMANDS.ENDERCHEST_PERMISSION),
            state(UtilityFile.COMMANDS.HAT_ENABLED, UtilityFile.COMMANDS.HAT_ALIASES,
                UtilityFile.COMMANDS.HAT_PERMISSION),
            state(UtilityFile.COMMANDS.CLEAR_INVENTORY_ENABLED,
                UtilityFile.COMMANDS.CLEAR_INVENTORY_ALIASES,
                UtilityFile.COMMANDS.CLEAR_INVENTORY_PERMISSION),
            state(UtilityFile.COMMANDS.REPAIR_ENABLED, UtilityFile.COMMANDS.REPAIR_ALIASES,
                UtilityFile.COMMANDS.REPAIR_PERMISSION),
            state(UtilityFile.COMMANDS.TELEPORT_ENABLED,
                UtilityFile.COMMANDS.TELEPORT_ALIASES,
                UtilityFile.COMMANDS.TELEPORT_PERMISSION),
            state(UtilityFile.COMMANDS.TELEPORT_HERE_ENABLED,
                UtilityFile.COMMANDS.TELEPORT_HERE_ALIASES,
                UtilityFile.COMMANDS.TELEPORT_HERE_PERMISSION),
            state(UtilityFile.COMMANDS.TOP_ENABLED, UtilityFile.COMMANDS.TOP_ALIASES,
                UtilityFile.COMMANDS.TOP_PERMISSION),
            state(UtilityFile.COMMANDS.DAY_ENABLED, UtilityFile.COMMANDS.DAY_ALIASES,
                UtilityFile.COMMANDS.DAY_PERMISSION),
            state(UtilityFile.COMMANDS.NIGHT_ENABLED, UtilityFile.COMMANDS.NIGHT_ALIASES,
                UtilityFile.COMMANDS.NIGHT_PERMISSION),
            state(UtilityFile.COMMANDS.TIME_ENABLED, UtilityFile.COMMANDS.TIME_ALIASES,
                UtilityFile.COMMANDS.TIME_PERMISSION),
            state(UtilityFile.COMMANDS.WEATHER_ENABLED, UtilityFile.COMMANDS.WEATHER_ALIASES,
                UtilityFile.COMMANDS.WEATHER_PERMISSION),
            state(UtilityFile.COMMANDS.SPAWN_ENABLED, UtilityFile.COMMANDS.SPAWN_ALIASES,
                UtilityFile.COMMANDS.SPAWN_PERMISSION),
            state(UtilityFile.COMMANDS.SET_SPAWN_ENABLED,
                UtilityFile.COMMANDS.SET_SPAWN_ALIASES,
                UtilityFile.COMMANDS.SET_SPAWN_PERMISSION),
            state(UtilityFile.COMMANDS.BACK_ENABLED, UtilityFile.COMMANDS.BACK_ALIASES,
                UtilityFile.COMMANDS.BACK_PERMISSION),
            state(UtilityFile.COMMANDS.NEAR_ENABLED, UtilityFile.COMMANDS.NEAR_ALIASES,
                UtilityFile.COMMANDS.NEAR_PERMISSION),
            state(UtilityFile.COMMANDS.WHOIS_ENABLED, UtilityFile.COMMANDS.WHOIS_ALIASES,
                UtilityFile.COMMANDS.WHOIS_PERMISSION),
            state(UtilityFile.COMMANDS.LIST_ENABLED, UtilityFile.COMMANDS.LIST_ALIASES,
                UtilityFile.COMMANDS.LIST_PERMISSION),
            state(UtilityFile.COMMANDS.AFK_ENABLED, UtilityFile.COMMANDS.AFK_ALIASES,
                UtilityFile.COMMANDS.AFK_PERMISSION),
            state(UtilityFile.COMMANDS.SUICIDE_ENABLED, UtilityFile.COMMANDS.SUICIDE_ALIASES,
                UtilityFile.COMMANDS.SUICIDE_PERMISSION),
            state(UtilityFile.COMMANDS.PERSONAL_TIME_ENABLED,
                UtilityFile.COMMANDS.PERSONAL_TIME_ALIASES,
                UtilityFile.COMMANDS.PERSONAL_TIME_PERMISSION),
            state(UtilityFile.COMMANDS.PERSONAL_WEATHER_ENABLED,
                UtilityFile.COMMANDS.PERSONAL_WEATHER_ALIASES,
                UtilityFile.COMMANDS.PERSONAL_WEATHER_PERMISSION),
            state(UtilityFile.COMMANDS.REAL_NAME_ENABLED, UtilityFile.COMMANDS.REAL_NAME_ALIASES,
                UtilityFile.COMMANDS.REAL_NAME_PERMISSION),
            state(UtilityFile.COMMANDS.NICK_ENABLED, UtilityFile.COMMANDS.NICK_ALIASES,
                UtilityFile.COMMANDS.NICK_PERMISSION),
            state(UtilityFile.COMMANDS.NICK_OFF_ENABLED, UtilityFile.COMMANDS.NICK_OFF_ALIASES,
                UtilityFile.COMMANDS.NICK_OFF_PERMISSION),
            state(UtilityFile.COMMANDS.INVSEE_ENABLED, UtilityFile.COMMANDS.INVSEE_ALIASES,
                UtilityFile.COMMANDS.INVSEE_PERMISSION),
            state(UtilityFile.COMMANDS.VANISH_ENABLED, UtilityFile.COMMANDS.VANISH_ALIASES,
                UtilityFile.COMMANDS.VANISH_PERMISSION),
            state(UtilityFile.COMMANDS.DISGUISE_ENABLED, UtilityFile.COMMANDS.DISGUISE_ALIASES,
                UtilityFile.COMMANDS.DISGUISE_PERMISSION),
            state(UtilityFile.COMMANDS.EXTINGUISH_ENABLED,
                UtilityFile.COMMANDS.EXTINGUISH_ALIASES,
                UtilityFile.COMMANDS.EXTINGUISH_PERMISSION),
            state(UtilityFile.COMMANDS.BURN_ENABLED, UtilityFile.COMMANDS.BURN_ALIASES,
                UtilityFile.COMMANDS.BURN_PERMISSION),
            state(UtilityFile.COMMANDS.GIVE_ENABLED, UtilityFile.COMMANDS.GIVE_ALIASES,
                UtilityFile.COMMANDS.GIVE_PERMISSION),
            state(UtilityFile.COMMANDS.ITEM_ENABLED, UtilityFile.COMMANDS.ITEM_ALIASES,
                UtilityFile.COMMANDS.ITEM_PERMISSION),
            state(UtilityFile.COMMANDS.MORE_ENABLED, UtilityFile.COMMANDS.MORE_ALIASES,
                UtilityFile.COMMANDS.MORE_PERMISSION),
            state(UtilityFile.COMMANDS.ENCHANT_ENABLED, UtilityFile.COMMANDS.ENCHANT_ALIASES,
                UtilityFile.COMMANDS.ENCHANT_PERMISSION),
            state(UtilityFile.COMMANDS.EXP_ENABLED, UtilityFile.COMMANDS.EXP_ALIASES,
                UtilityFile.COMMANDS.EXP_PERMISSION),
            state(UtilityFile.COMMANDS.JOIN_NOTIFY_ENABLED,
                UtilityFile.COMMANDS.JOIN_NOTIFY_ALIASES,
                UtilityFile.COMMANDS.JOIN_NOTIFY_PERMISSION)
        );
    }

    private UtilityPolicySettings policy() {
        return new UtilityPolicySettings(
            UtilityFile.POLICY.NEAR_RADIUS,
            UtilityFile.POLICY.TOP_EXTRA_Y,
            UtilityFile.POLICY.BACK_CAPTURE_TELEPORTS,
            UtilityFile.POLICY.BACK_CAPTURE_DEATHS,
            UtilityFile.POLICY.REPAIR_ALL_ARMOR,
            UtilityFile.POLICY.MAX_SPEED,
            UtilityFile.POLICY.DEFAULT_BURN_SECONDS,
            UtilityFile.POLICY.MAX_GIVE_AMOUNT,
            UtilityFile.POLICY.MAX_EXP_LEVEL_CHANGE
        );
    }

    private UtilityMessages messages() {
        return new UtilityMessages(
            UtilityFile.MESSAGES.ONLY_PLAYER,
            UtilityFile.MESSAGES.NO_PERMISSION,
            UtilityFile.MESSAGES.INVALID_ARGUMENT,
            UtilityFile.MESSAGES.PLAYER_NOT_FOUND,
            UtilityFile.MESSAGES.COMMAND_DISABLED,
            UtilityFile.MESSAGES.ERROR,
            UtilityFile.MESSAGES.FLY_ENABLED,
            UtilityFile.MESSAGES.FLY_DISABLED,
            UtilityFile.MESSAGES.GOD_ENABLED,
            UtilityFile.MESSAGES.GOD_DISABLED,
            UtilityFile.MESSAGES.HEALED,
            UtilityFile.MESSAGES.FED,
            UtilityFile.MESSAGES.GAMEMODE,
            UtilityFile.MESSAGES.SPEED,
            UtilityFile.MESSAGES.WORKBENCH,
            UtilityFile.MESSAGES.ENDERCHEST,
            UtilityFile.MESSAGES.HAT,
            UtilityFile.MESSAGES.HAT_EMPTY,
            UtilityFile.MESSAGES.CLEARED,
            UtilityFile.MESSAGES.REPAIRED,
            UtilityFile.MESSAGES.NOTHING_TO_REPAIR,
            UtilityFile.MESSAGES.TELEPORTED,
            UtilityFile.MESSAGES.TOP,
            UtilityFile.MESSAGES.TIME,
            UtilityFile.MESSAGES.WEATHER,
            UtilityFile.MESSAGES.SPAWN_SET,
            UtilityFile.MESSAGES.SPAWN,
            UtilityFile.MESSAGES.BACK_SAVED,
            UtilityFile.MESSAGES.BACK_NONE,
            UtilityFile.MESSAGES.BACK,
            UtilityFile.MESSAGES.NEAR_EMPTY,
            UtilityFile.MESSAGES.NEAR_LIST,
            UtilityFile.MESSAGES.WHOIS,
            UtilityFile.MESSAGES.LIST,
            UtilityFile.MESSAGES.HELP_FLY,
            UtilityFile.MESSAGES.HELP_GOD,
            UtilityFile.MESSAGES.HELP_HEAL,
            UtilityFile.MESSAGES.HELP_FEED,
            UtilityFile.MESSAGES.HELP_GAMEMODE,
            UtilityFile.MESSAGES.HELP_SPEED,
            UtilityFile.MESSAGES.HELP_FLY_SPEED,
            UtilityFile.MESSAGES.HELP_WALK_SPEED,
            UtilityFile.MESSAGES.HELP_REPAIR,
            UtilityFile.MESSAGES.HELP_TP,
            UtilityFile.MESSAGES.HELP_TPHERE,
            UtilityFile.MESSAGES.HELP_TIME,
            UtilityFile.MESSAGES.HELP_WEATHER,
            UtilityFile.MESSAGES.AFK_ENABLED,
            UtilityFile.MESSAGES.AFK_DISABLED,
            UtilityFile.MESSAGES.SUICIDE,
            UtilityFile.MESSAGES.PERSONAL_TIME,
            UtilityFile.MESSAGES.PERSONAL_TIME_RESET,
            UtilityFile.MESSAGES.PERSONAL_WEATHER,
            UtilityFile.MESSAGES.PERSONAL_WEATHER_RESET,
            UtilityFile.MESSAGES.REAL_NAME,
            UtilityFile.MESSAGES.NICK_SET,
            UtilityFile.MESSAGES.NICK_RESET,
            UtilityFile.MESSAGES.INVSEE,
            UtilityFile.MESSAGES.VANISH_ENABLED_MESSAGE,
            UtilityFile.MESSAGES.VANISH_DISABLED_MESSAGE,
            UtilityFile.MESSAGES.DISGUISE_SET,
            UtilityFile.MESSAGES.DISGUISE_RESET,
            UtilityFile.MESSAGES.EXTINGUISHED,
            UtilityFile.MESSAGES.BURNED,
            UtilityFile.MESSAGES.INVALID_NUMBER,
            UtilityFile.MESSAGES.INVALID_ITEM,
            UtilityFile.MESSAGES.GIVEN,
            UtilityFile.MESSAGES.MORE,
            UtilityFile.MESSAGES.ENCHANTED,
            UtilityFile.MESSAGES.EXP,
            UtilityFile.MESSAGES.HELP_AFK,
            UtilityFile.MESSAGES.HELP_PTIME,
            UtilityFile.MESSAGES.HELP_PWEATHER,
            UtilityFile.MESSAGES.HELP_REALNAME,
            UtilityFile.MESSAGES.HELP_NICK,
            UtilityFile.MESSAGES.HELP_INVSEE,
            UtilityFile.MESSAGES.HELP_VANISH,
            UtilityFile.MESSAGES.HELP_DISGUISE,
            UtilityFile.MESSAGES.HELP_BURN,
            UtilityFile.MESSAGES.HELP_GIVE,
            UtilityFile.MESSAGES.HELP_ITEM,
            UtilityFile.MESSAGES.HELP_ENCHANT,
            UtilityFile.MESSAGES.HELP_EXP,
            UtilityFile.MESSAGES.JOIN_NOTIFY_ENABLED_MESSAGE,
            UtilityFile.MESSAGES.JOIN_NOTIFY_DISABLED_MESSAGE,
            UtilityFile.MESSAGES.HELP_JOIN_NOTIFY
        );
    }

    private UtilityCommandState state(
        boolean enabled,
        Collection<String> aliases,
        String permission
    ) {
        String resolvedPermission = permission == null ? "" : permission;

        return new UtilityCommandState(enabled, list(aliases), resolvedPermission);
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
