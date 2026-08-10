package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.ModFile;
import ir.naiolix.networkcore.configuration.settings.mod.ModCommandSettings;
import ir.naiolix.networkcore.configuration.settings.mod.ModItemSettings;
import ir.naiolix.networkcore.configuration.settings.mod.ModMessages;
import ir.naiolix.networkcore.configuration.settings.mod.ModPolicySettings;
import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;

import java.util.Collection;
import java.util.List;

public final class ModSettingsResolver {

    public ModSettings resolve() {
        return new ModSettings(commands(), policy(), items(), messages());
    }

    private ModCommandSettings commands() {
        return new ModCommandSettings(
            list(ModFile.COMMANDS.MOD_ALIASES),
            list(ModFile.COMMANDS.FREEZE_ALIASES),
            list(ModFile.COMMANDS.UNFREEZE_ALIASES),
            list(ModFile.COMMANDS.INSPECT_ALIASES),
            ModFile.COMMANDS.MOD_PERMISSION,
            ModFile.COMMANDS.FREEZE_PERMISSION,
            ModFile.COMMANDS.INSPECT_PERMISSION
        );
    }

    private ModPolicySettings policy() {
        return new ModPolicySettings(
            ModFile.POLICY.RESTORE_ON_QUIT,
            ModFile.POLICY.CANCEL_DAMAGE,
            ModFile.POLICY.CANCEL_DROPS,
            ModFile.POLICY.CANCEL_INVENTORY_CLICK
        );
    }

    private ModItemSettings items() {
        return new ModItemSettings(
            ModFile.ITEMS.FREEZE_SLOT,
            ModFile.ITEMS.FREEZE_MATERIAL,
            ModFile.ITEMS.FREEZE_NAME,
            list(ModFile.ITEMS.FREEZE_LORE),
            ModFile.ITEMS.INSPECT_SLOT,
            ModFile.ITEMS.INSPECT_MATERIAL,
            ModFile.ITEMS.INSPECT_NAME,
            list(ModFile.ITEMS.INSPECT_LORE),
            ModFile.ITEMS.EXIT_SLOT,
            ModFile.ITEMS.EXIT_MATERIAL,
            ModFile.ITEMS.EXIT_NAME,
            list(ModFile.ITEMS.EXIT_LORE)
        );
    }

    private ModMessages messages() {
        return new ModMessages(
            ModFile.MESSAGES.NO_PERMISSION,
            ModFile.MESSAGES.ONLY_PLAYER,
            ModFile.MESSAGES.INVALID_ARGUMENT,
            ModFile.MESSAGES.PLAYER_NOT_FOUND,
            ModFile.MESSAGES.MOD_ENABLED,
            ModFile.MESSAGES.MOD_DISABLED,
            ModFile.MESSAGES.MOD_ALREADY_DISABLED,
            ModFile.MESSAGES.TARGET_FROZEN,
            ModFile.MESSAGES.TARGET_UNFROZEN,
            ModFile.MESSAGES.FROZEN,
            ModFile.MESSAGES.UNFROZEN,
            ModFile.MESSAGES.FROZEN_MOVE,
            ModFile.MESSAGES.INSPECTED,
            ModFile.MESSAGES.SELECTOR_EMPTY,
            ModFile.MESSAGES.SELECTOR_SEARCH,
            ModFile.MESSAGES.HELP_MOD,
            ModFile.MESSAGES.HELP_FREEZE,
            ModFile.MESSAGES.HELP_INSPECT
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
