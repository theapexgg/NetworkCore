package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.TravelFile;
import ir.naiolix.networkcore.configuration.settings.travel.TravelCommandSettings;
import ir.naiolix.networkcore.configuration.settings.travel.TravelCommandState;
import ir.naiolix.networkcore.configuration.settings.travel.TravelGuiSettings;
import ir.naiolix.networkcore.configuration.settings.travel.TravelMessages;
import ir.naiolix.networkcore.configuration.settings.travel.TravelPolicySettings;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class TravelSettingsResolver {

    public TravelSettings resolve() {
        return new TravelSettings(commands(), policy(), gui(), messages());
    }

    private TravelCommandSettings commands() {
        return new TravelCommandSettings(
            state(TravelFile.COMMANDS.HOME_ENABLED, TravelFile.COMMANDS.HOME_ALIASES,
                TravelFile.COMMANDS.HOME_PERMISSION),
            state(TravelFile.COMMANDS.HOMES_ENABLED, TravelFile.COMMANDS.HOMES_ALIASES,
                TravelFile.COMMANDS.HOMES_PERMISSION),
            state(TravelFile.COMMANDS.SET_HOME_ENABLED, TravelFile.COMMANDS.SET_HOME_ALIASES,
                TravelFile.COMMANDS.SET_HOME_PERMISSION),
            state(TravelFile.COMMANDS.DELETE_HOME_ENABLED,
                TravelFile.COMMANDS.DELETE_HOME_ALIASES,
                TravelFile.COMMANDS.DELETE_HOME_PERMISSION),
            state(TravelFile.COMMANDS.WARP_ENABLED, TravelFile.COMMANDS.WARP_ALIASES,
                TravelFile.COMMANDS.WARP_PERMISSION),
            state(TravelFile.COMMANDS.WARPS_ENABLED, TravelFile.COMMANDS.WARPS_ALIASES,
                TravelFile.COMMANDS.WARPS_PERMISSION),
            state(TravelFile.COMMANDS.SET_WARP_ENABLED, TravelFile.COMMANDS.SET_WARP_ALIASES,
                TravelFile.COMMANDS.SET_WARP_PERMISSION),
            state(TravelFile.COMMANDS.DELETE_WARP_ENABLED,
                TravelFile.COMMANDS.DELETE_WARP_ALIASES,
                TravelFile.COMMANDS.DELETE_WARP_PERMISSION),
            state(TravelFile.COMMANDS.SPAWN_ENABLED, TravelFile.COMMANDS.SPAWN_ALIASES,
                TravelFile.COMMANDS.SPAWN_PERMISSION),
            state(TravelFile.COMMANDS.SET_SPAWN_ENABLED,
                TravelFile.COMMANDS.SET_SPAWN_ALIASES,
                TravelFile.COMMANDS.SET_SPAWN_PERMISSION)
        );
    }

    private TravelPolicySettings policy() {
        return new TravelPolicySettings(
            TravelFile.POLICY.DEFAULT_HOME_LIMIT,
            Duration.ofSeconds(Math.max(0, TravelFile.POLICY.TELEPORT_DELAY_SECONDS)),
            TravelFile.POLICY.CANCEL_ON_MOVE,
            TravelFile.POLICY.HOME_LIMIT_BYPASS_PERMISSION
        );
    }

    private TravelGuiSettings gui() {
        return new TravelGuiSettings(
            TravelFile.GUI.BORDER_MATERIAL,
            TravelFile.GUI.HOME_MATERIAL,
            TravelFile.GUI.WARP_MATERIAL,
            TravelFile.GUI.EMPTY_MATERIAL,
            TravelFile.GUI.PREVIOUS_MATERIAL,
            TravelFile.GUI.NEXT_MATERIAL
        );
    }

    private TravelMessages messages() {
        return new TravelMessages(
            TravelFile.MESSAGES.ONLY_PLAYER,
            TravelFile.MESSAGES.NO_PERMISSION,
            TravelFile.MESSAGES.INVALID_ARGUMENT,
            TravelFile.MESSAGES.PLAYER_NOT_FOUND,
            TravelFile.MESSAGES.COMMAND_DISABLED,
            TravelFile.MESSAGES.ERROR,
            TravelFile.MESSAGES.HOME_SET,
            TravelFile.MESSAGES.HOME_DELETED,
            TravelFile.MESSAGES.HOME_NOT_FOUND,
            TravelFile.MESSAGES.HOME_LIMIT,
            TravelFile.MESSAGES.HOME_EMPTY,
            TravelFile.MESSAGES.WARP_SET,
            TravelFile.MESSAGES.WARP_DELETED,
            TravelFile.MESSAGES.WARP_NOT_FOUND,
            TravelFile.MESSAGES.WARP_EMPTY,
            TravelFile.MESSAGES.SPAWN_SET,
            TravelFile.MESSAGES.SPAWN_NOT_SET,
            TravelFile.MESSAGES.TELEPORT_START,
            TravelFile.MESSAGES.TELEPORT_DONE,
            TravelFile.MESSAGES.TELEPORT_CANCELLED,
            TravelFile.MESSAGES.DIFFERENT_SERVER,
            TravelFile.MESSAGES.HELP_HOME,
            TravelFile.MESSAGES.HELP_SETHOME,
            TravelFile.MESSAGES.HELP_DELHOME,
            TravelFile.MESSAGES.HELP_WARP,
            TravelFile.MESSAGES.HELP_SETWARP,
            TravelFile.MESSAGES.HELP_DELWARP
        );
    }

    private TravelCommandState state(
        boolean enabled,
        Collection<String> aliases,
        String permission
    ) {
        String resolvedPermission = permission == null ? "" : permission;
        return new TravelCommandState(enabled, list(aliases), resolvedPermission);
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
