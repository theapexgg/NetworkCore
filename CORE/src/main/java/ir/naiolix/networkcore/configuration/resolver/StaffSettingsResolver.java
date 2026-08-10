package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.StaffFile;
import ir.naiolix.networkcore.configuration.settings.staff.StaffChannelSettings;
import ir.naiolix.networkcore.configuration.settings.staff.StaffCommandSettings;
import ir.naiolix.networkcore.configuration.settings.staff.StaffMessages;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class StaffSettingsResolver {

    public StaffSettings resolve() {
        StaffCommandSettings commands = new StaffCommandSettings(
            list(StaffFile.COMMANDS.STAFFCHAT_ALIASES),
            list(StaffFile.COMMANDS.ADMINCHAT_ALIASES),
            list(StaffFile.COMMANDS.HELPOP_ALIASES),
            list(StaffFile.COMMANDS.STAFFLIST_ALIASES),
            StaffFile.COMMANDS.STAFFCHAT_PERMISSION,
            StaffFile.COMMANDS.ADMINCHAT_PERMISSION,
            StaffFile.COMMANDS.HELPOP_PERMISSION,
            StaffFile.COMMANDS.STAFFLIST_PERMISSION,
            StaffFile.COMMANDS.RECEIVE_STAFF_PERMISSION,
            StaffFile.COMMANDS.RECEIVE_ADMIN_PERMISSION,
            StaffFile.COMMANDS.RECEIVE_ALERT_PERMISSION
        );
        StaffChannelSettings channels = new StaffChannelSettings(
            Duration.ofMillis(StaffFile.CHANNELS.STAFFCHAT_RATE_LIMIT_MS),
            Duration.ofMillis(StaffFile.CHANNELS.ADMINCHAT_RATE_LIMIT_MS),
            Duration.ofMillis(StaffFile.CHANNELS.HELPOP_RATE_LIMIT_MS),
            StaffFile.CHANNELS.MAX_MESSAGE_LENGTH,
            StaffFile.CHANNELS.STAFFCHAT_FORMAT,
            StaffFile.CHANNELS.ADMINCHAT_FORMAT,
            StaffFile.CHANNELS.HELPOP_FORMAT,
            StaffFile.CHANNELS.STAFF_TRANSFER_FORMAT
        );

        return new StaffSettings(commands, channels, messages());
    }

    private StaffMessages messages() {
        return new StaffMessages(
            StaffFile.MESSAGES.NO_PERMISSION,
            StaffFile.MESSAGES.INVALID_ARGUMENT,
            StaffFile.MESSAGES.ERROR,
            StaffFile.MESSAGES.EMPTY_MESSAGE,
            StaffFile.MESSAGES.RATE_LIMITED,
            StaffFile.MESSAGES.TRANSPORT_UNAVAILABLE,
            StaffFile.MESSAGES.HELPOP_SENT,
            StaffFile.MESSAGES.HELP_STAFFCHAT,
            StaffFile.MESSAGES.HELP_ADMINCHAT,
            StaffFile.MESSAGES.HELP_HELPOP,
            StaffFile.MESSAGES.HELP_STAFFLIST,
            StaffFile.MESSAGES.STAFFLIST_HEADER,
            StaffFile.MESSAGES.STAFFLIST_EMPTY,
            StaffFile.MESSAGES.STAFFLIST_SERVER_LINE
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
