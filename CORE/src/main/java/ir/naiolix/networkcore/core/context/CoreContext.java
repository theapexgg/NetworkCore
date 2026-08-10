package ir.naiolix.networkcore.core.context;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.hook.HookManager;
import ir.naiolix.networkcore.libraries.command.registration.CommandRegistry;
import ir.naiolix.networkcore.libraries.gui.GuiSessionManager;
import ir.naiolix.networkcore.libraries.gui.GuiTemplateRegistry;
import ir.naiolix.networkcore.logger.Logger;
import ir.naiolix.networkcore.util.frequency.FrequencyService;

public record CoreContext(
    NetworkCorePlugin plugin,
    ConfigurationManager configuration,
    TaskExecutor executor,
    DatabaseManager database,
    HookManager hooks,
    FrequencyService frequency,
    CommandRegistry commands,
    GuiTemplateRegistry guiTemplates,
    GuiSessionManager guiSessions,
    Logger logger
) {
}
