package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.PunishmentFile;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentCommandSettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentGuiSettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentMessages;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentPolicySettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentLadderSettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentReasonSettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class PunishmentSettingsResolver {

    public PunishmentSettings resolve() {
        return new PunishmentSettings(commands(), policy(), messages(), reasons(), ladders(), gui());
    }

    private PunishmentCommandSettings commands() {
        return new PunishmentCommandSettings(
            list(PunishmentFile.COMMANDS.BAN_ALIASES),
            list(PunishmentFile.COMMANDS.TEMPBAN_ALIASES),
            list(PunishmentFile.COMMANDS.UNBAN_ALIASES),
            list(PunishmentFile.COMMANDS.MUTE_ALIASES),
            list(PunishmentFile.COMMANDS.TEMPMUTE_ALIASES),
            list(PunishmentFile.COMMANDS.UNMUTE_ALIASES),
            list(PunishmentFile.COMMANDS.WARN_ALIASES),
            list(PunishmentFile.COMMANDS.KICK_ALIASES),
            list(PunishmentFile.COMMANDS.BLACKLIST_ALIASES),
            list(PunishmentFile.COMMANDS.UNBLACKLIST_ALIASES),
            list(PunishmentFile.COMMANDS.HISTORY_ALIASES),
            list(PunishmentFile.COMMANDS.PUNISHMENTS_ALIASES),
            list(PunishmentFile.COMMANDS.PUNISH_ALIASES),
            list(PunishmentFile.COMMANDS.STAFFHISTORY_ALIASES),
            PunishmentFile.COMMANDS.BAN_PERMISSION,
            PunishmentFile.COMMANDS.TEMPBAN_PERMISSION,
            PunishmentFile.COMMANDS.UNBAN_PERMISSION,
            PunishmentFile.COMMANDS.MUTE_PERMISSION,
            PunishmentFile.COMMANDS.TEMPMUTE_PERMISSION,
            PunishmentFile.COMMANDS.UNMUTE_PERMISSION,
            PunishmentFile.COMMANDS.WARN_PERMISSION,
            PunishmentFile.COMMANDS.KICK_PERMISSION,
            PunishmentFile.COMMANDS.BLACKLIST_PERMISSION,
            PunishmentFile.COMMANDS.UNBLACKLIST_PERMISSION,
            PunishmentFile.COMMANDS.HISTORY_PERMISSION,
            PunishmentFile.COMMANDS.PUNISHMENTS_PERMISSION,
            PunishmentFile.COMMANDS.PUNISH_PERMISSION,
            PunishmentFile.COMMANDS.STAFFHISTORY_PERMISSION
        );
    }

    private PunishmentPolicySettings policy() {
        return new PunishmentPolicySettings(
            duration(PunishmentFile.POLICY.DEFAULT_BAN_DURATION, Duration.ZERO),
            duration(PunishmentFile.POLICY.DEFAULT_MUTE_DURATION, Duration.ofDays(1L)),
            duration(PunishmentFile.POLICY.MAX_TEMPORARY_DURATION, Duration.ofDays(365L)),
            PunishmentFile.POLICY.REASON_MIN_LENGTH,
            PunishmentFile.POLICY.REASON_MAX_LENGTH,
            PunishmentFile.POLICY.HISTORY_LIMIT,
            PunishmentFile.POLICY.BLOCK_CHAT_WHEN_MUTED,
            PunishmentFile.POLICY.BLOCK_PRIVATE_MESSAGES_WHEN_MUTED,
            PunishmentFile.POLICY.ENFORCE_LOGIN_BANS,
            PunishmentFile.POLICY.ENFORCE_IP_BLACKLIST,
            list(PunishmentFile.POLICY.ONLINE_BAN_JAIL_COMMANDS),
            PunishmentFile.POLICY.BAN_SCOPE_MODE,
            list(PunishmentFile.POLICY.BAN_ENFORCED_SERVERS),
            list(PunishmentFile.POLICY.BAN_EXEMPT_SERVERS)
        );
    }

    private PunishmentMessages messages() {
        return new PunishmentMessages(
            PunishmentFile.MESSAGES.ONLY_PLAYER,
            PunishmentFile.MESSAGES.NO_PERMISSION,
            PunishmentFile.MESSAGES.INVALID_ARGUMENT,
            PunishmentFile.MESSAGES.PLAYER_NOT_FOUND,
            PunishmentFile.MESSAGES.ERROR,
            PunishmentFile.MESSAGES.INVALID_DURATION,
            PunishmentFile.MESSAGES.INVALID_REASON,
            PunishmentFile.MESSAGES.ALREADY_ACTIVE,
            PunishmentFile.MESSAGES.NOT_ACTIVE,
            PunishmentFile.MESSAGES.BAN_CREATED,
            PunishmentFile.MESSAGES.MUTE_CREATED,
            PunishmentFile.MESSAGES.WARN_CREATED,
            PunishmentFile.MESSAGES.KICK_CREATED,
            PunishmentFile.MESSAGES.BLACKLIST_CREATED,
            PunishmentFile.MESSAGES.PUNISHMENT_REVOKED,
            PunishmentFile.MESSAGES.MUTED_CHAT,
            PunishmentFile.MESSAGES.BANNED_LOGIN,
            PunishmentFile.MESSAGES.BLACKLISTED_LOGIN,
            PunishmentFile.MESSAGES.HISTORY_HEADER,
            PunishmentFile.MESSAGES.HISTORY_ENTRY,
            PunishmentFile.MESSAGES.HISTORY_EMPTY,
            PunishmentFile.MESSAGES.HELP_BAN,
            PunishmentFile.MESSAGES.HELP_TEMPBAN,
            PunishmentFile.MESSAGES.HELP_UNBAN,
            PunishmentFile.MESSAGES.HELP_MUTE,
            PunishmentFile.MESSAGES.HELP_TEMPMUTE,
            PunishmentFile.MESSAGES.HELP_UNMUTE,
            PunishmentFile.MESSAGES.HELP_WARN,
            PunishmentFile.MESSAGES.HELP_KICK,
            PunishmentFile.MESSAGES.HELP_BLACKLIST,
            PunishmentFile.MESSAGES.HELP_UNBLACKLIST,
            PunishmentFile.MESSAGES.HELP_HISTORY,
            PunishmentFile.MESSAGES.HELP_PUNISH,
            PunishmentFile.MESSAGES.HELP_STAFFHISTORY,
            PunishmentFile.MESSAGES.GUI_OPENED,
            PunishmentFile.MESSAGES.GUI_CONSOLE_UNAVAILABLE
        );
    }

    private PunishmentReasonSettings reasons() {
        return new PunishmentReasonSettings(list(PunishmentFile.REASONS.ENTRIES));
    }

    private PunishmentLadderSettings ladders() {
        return new PunishmentLadderSettings(
            list(PunishmentFile.LADDERS.BAN),
            list(PunishmentFile.LADDERS.MUTE),
            list(PunishmentFile.LADDERS.BAN_TEMPLATES),
            list(PunishmentFile.LADDERS.MUTE_TEMPLATES)
        );
    }

    private PunishmentGuiSettings gui() {
        return new PunishmentGuiSettings(
            PunishmentFile.GUI.PUNISH_TITLE,
            PunishmentFile.GUI.HISTORY_TITLE,
            PunishmentFile.GUI.STAFF_HISTORY_TITLE,
            PunishmentFile.GUI.BORDER_MATERIAL,
            PunishmentFile.GUI.PREVIOUS_MATERIAL,
            PunishmentFile.GUI.NEXT_MATERIAL,
            PunishmentFile.GUI.BACK_MATERIAL,
            PunishmentFile.GUI.EMPTY_MATERIAL,
            PunishmentFile.GUI.CATEGORY_MATERIAL
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }

    private Duration duration(String value, Duration fallback) {
        return DurationParser.parse(value).orElse(fallback);
    }
}
