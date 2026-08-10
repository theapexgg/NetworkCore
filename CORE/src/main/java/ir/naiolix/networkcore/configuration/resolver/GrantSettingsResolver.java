package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.GrantFile;
import ir.naiolix.networkcore.configuration.settings.grant.GrantCommandSettings;
import ir.naiolix.networkcore.configuration.settings.grant.GrantGuiSettings;
import ir.naiolix.networkcore.configuration.settings.grant.GrantMessages;
import ir.naiolix.networkcore.configuration.settings.grant.GrantPolicySettings;
import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class GrantSettingsResolver {

    public GrantSettings resolve() {
        return new GrantSettings(commands(), policy(), gui(), messages());
    }

    private GrantCommandSettings commands() {
        return new GrantCommandSettings(
            list(GrantFile.COMMANDS.GRANT_ALIASES),
            GrantFile.COMMANDS.GRANT_PERMISSION
        );
    }

    private GrantPolicySettings policy() {
        return new GrantPolicySettings(
            list(GrantFile.POLICY.RANKS),
            list(GrantFile.POLICY.DURATION_TEMPLATES),
            list(GrantFile.POLICY.REASON_TEMPLATES),
            GrantFile.POLICY.RANK_PERMISSION_FORMAT,
            DurationParser.parse(GrantFile.POLICY.DEFAULT_DURATION).orElse(Duration.ZERO),
            GrantFile.POLICY.DEFAULT_REASON
        );
    }

    private GrantGuiSettings gui() {
        return new GrantGuiSettings(
            GrantFile.GUI.TITLE,
            GrantFile.GUI.BORDER_MATERIAL,
            GrantFile.GUI.PREVIOUS_MATERIAL,
            GrantFile.GUI.NEXT_MATERIAL,
            GrantFile.GUI.BACK_MATERIAL
        );
    }

    private GrantMessages messages() {
        return new GrantMessages(
            GrantFile.MESSAGES.ONLY_PLAYER,
            GrantFile.MESSAGES.NO_PERMISSION,
            GrantFile.MESSAGES.INVALID_ARGUMENT,
            GrantFile.MESSAGES.PLAYER_NOT_FOUND,
            GrantFile.MESSAGES.GROUP_NOT_ALLOWED,
            GrantFile.MESSAGES.RANK_NO_PERMISSION,
            GrantFile.MESSAGES.LUCKPERMS_UNAVAILABLE,
            GrantFile.MESSAGES.ERROR,
            GrantFile.MESSAGES.GRANTED,
            GrantFile.MESSAGES.HELP_GRANT
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
