package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.ReportFile;
import ir.naiolix.networkcore.configuration.settings.report.ReportCommandSettings;
import ir.naiolix.networkcore.configuration.settings.report.ReportGuiSettings;
import ir.naiolix.networkcore.configuration.settings.report.ReportMessages;
import ir.naiolix.networkcore.configuration.settings.report.ReportPolicySettings;
import ir.naiolix.networkcore.configuration.settings.report.ReportSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

public final class ReportSettingsResolver {

    public ReportSettings resolve() {
        return new ReportSettings(commands(), policy(), gui(), messages());
    }

    private ReportCommandSettings commands() {
        return new ReportCommandSettings(
            list(ReportFile.COMMANDS.REPORT_ALIASES),
            list(ReportFile.COMMANDS.REPORTS_ALIASES),
            list(ReportFile.COMMANDS.REPORTBAN_ALIASES),
            list(ReportFile.COMMANDS.UNREPORTBAN_ALIASES),
            ReportFile.COMMANDS.REPORT_PERMISSION,
            ReportFile.COMMANDS.REPORTS_PERMISSION,
            ReportFile.COMMANDS.REPORTBAN_PERMISSION,
            ReportFile.COMMANDS.UNREPORTBAN_PERMISSION
        );
    }

    private ReportPolicySettings policy() {
        return new ReportPolicySettings(
            Duration.ofSeconds(Math.max(0, ReportFile.POLICY.REPORT_COOLDOWN_SECONDS)),
            Duration.ofMillis(Math.max(0, ReportFile.POLICY.GUI_MESSAGE_FREQUENCY_MS)),
            Math.max(1, ReportFile.POLICY.PAGE_SIZE),
            ReportFile.POLICY.NOTIFY_STAFF
        );
    }

    private ReportGuiSettings gui() {
        return new ReportGuiSettings(
            ReportFile.GUI.TITLE,
            ReportFile.GUI.STATUS_TITLE,
            ReportFile.GUI.BORDER_MATERIAL,
            ReportFile.GUI.REPORT_MATERIAL,
            ReportFile.GUI.ACTIVE_MATERIAL,
            ReportFile.GUI.CLAIMED_MATERIAL,
            ReportFile.GUI.ARCHIVED_MATERIAL,
            ReportFile.GUI.DELETED_MATERIAL,
            ReportFile.GUI.BACK_MATERIAL
        );
    }

    private ReportMessages messages() {
        return new ReportMessages(
            ReportFile.MESSAGES.REPORTED,
            ReportFile.MESSAGES.COOLDOWN,
            ReportFile.MESSAGES.REPORT_BANNED,
            ReportFile.MESSAGES.REPORTBAN_CREATED,
            ReportFile.MESSAGES.REPORTBAN_REVOKED,
            ReportFile.MESSAGES.REPORTBAN_NOT_ACTIVE,
            ReportFile.MESSAGES.PLAYER_NOT_FOUND,
            ReportFile.MESSAGES.LOAD_FAILED,
            ReportFile.MESSAGES.UPDATE_FAILED,
            ReportFile.MESSAGES.STATUS_UPDATED,
            ReportFile.MESSAGES.HELP_REPORT,
            ReportFile.MESSAGES.HELP_REPORTBAN,
            ReportFile.MESSAGES.HELP_UNREPORTBAN
        );
    }

    private List<String> list(Collection<String> values) {
        return values == null ? List.of() : values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }
}
