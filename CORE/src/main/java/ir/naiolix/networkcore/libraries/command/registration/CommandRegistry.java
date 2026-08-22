package ir.naiolix.networkcore.libraries.command.registration;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.permission.CommandPermissionService;
import ir.naiolix.networkcore.logger.Logger;
import org.bukkit.command.CommandMap;
import ir.naiolix.networkcore.util.compat.CommandMapCompat;

import java.util.ArrayList;
import java.util.List;

public final class CommandRegistry {

    private final NetworkCorePlugin plugin;
    private final CommandPermissionService permissions;
    private final Logger logger;
    private final List<DynamicBukkitCommand> registered;

    public CommandRegistry(
        NetworkCorePlugin plugin,
        CommandPermissionService permissions,
        Logger logger
    ) {
        this.plugin = plugin;
        this.permissions = permissions;
        this.logger = logger;
        this.registered = new ArrayList<>();
    }

    public void register(AbstractCommand command, List<String> configuredAliases) {
        register(command, configuredAliases, command.metadata().permission());
    }

    public void register(
        AbstractCommand command,
        List<String> configuredAliases,
        String configuredPermission
    ) {
        CommandMap commandMap = CommandMapCompat.commandMap();
        CommandMapCompat.unregisterStale(
            commandMap,
            DynamicBukkitCommand.class.getName(),
            command.metadata().name()
        );
        List<String> aliases = configuredAliases.isEmpty()
            ? command.metadata().aliases()
            : List.copyOf(configuredAliases);
        CommandMapCompat.takeUnprefixed(commandMap, command.metadata().name());
        for (String alias : aliases) {
            CommandMapCompat.takeUnprefixed(commandMap, alias);
        }
        DynamicBukkitCommand dynamic = new DynamicBukkitCommand(
            this.plugin,
            command,
            aliases,
            configuredPermission,
            this.permissions,
            this.logger
        );

        commandMap.register(this.plugin.getName().toLowerCase(), dynamic);
        this.registered.add(dynamic);
    }

    public void unregisterAll() {
        CommandMap commandMap = CommandMapCompat.commandMap();

        for (DynamicBukkitCommand command : this.registered) {
            CommandMapCompat.unregister(commandMap, command);
        }

        this.registered.clear();
    }
}
