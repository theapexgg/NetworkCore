package ir.naiolix.networkcore.libraries.command.registration;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.CommandMetadata;
import ir.naiolix.networkcore.libraries.command.CommandSenderResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.permission.CommandPermissionService;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.logger.Logger;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;

import java.util.Arrays;
import java.util.List;

final class DynamicBukkitCommand extends BukkitCommand {

    private final NetworkCorePlugin plugin;
    private final AbstractCommand delegate;
    private final String permission;
    private final CommandPermissionService permissions;
    private final CommandSenderResolver senderResolver;
    private final Logger logger;

    DynamicBukkitCommand(
        NetworkCorePlugin plugin,
        AbstractCommand delegate,
        List<String> aliases,
        String permission,
        CommandPermissionService permissions,
        Logger logger
    ) {
        super(
            delegate.metadata().name(),
            delegate.metadata().description(),
            "/" + delegate.metadata().name(),
            aliases
        );
        this.plugin = plugin;
        this.delegate = delegate;
        this.permission = permission == null ? "" : permission;
        this.permissions = permissions;
        this.senderResolver = new CommandSenderResolver();
        this.logger = logger;
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] arguments) {
        if (!this.plugin.isEnabled()) {
            return true;
        }

        List<String> values = List.copyOf(Arrays.asList(arguments));
        CommandMetadata metadata = this.delegate.metadata();

        try {
            if (!supportsSender(metadata, sender)) {
                this.delegate.failed(sender, values, Failed.SENDER_NOT_SUPPORTED);
                return true;
            }

            if (!this.permissions.hasPermission(sender, this.permission)) {
                this.delegate.failed(sender, values, Failed.NO_PERMISSION);
                return true;
            }

            if (values.size() == 1 && values.get(0).equalsIgnoreCase("help")) {
                this.delegate.help(sender);
                return true;
            }

            this.delegate.execute(sender, values);
        } catch (RuntimeException exception) {
            this.logger.error("Command execution failed for /{}.", metadata.name());
            this.logger.print(exception);

            if (this.plugin.isEnabled()) {
                try {
                    this.delegate.failed(sender, values, Failed.EXCEPTION);
                } catch (RuntimeException failureException) {
                    this.logger.error("Command failure handler failed for /{}.", metadata.name());
                    this.logger.print(failureException);
                }
            }
        }

        return true;
    }

    @Override
    public List<String> tabComplete(
        CommandSender sender,
        String alias,
        String[] arguments
    ) {
        if (!this.plugin.isEnabled()) {
            return List.of();
        }

        List<String> values = List.copyOf(Arrays.asList(arguments));
        CommandMetadata metadata = this.delegate.metadata();

        if (!supportsSender(metadata, sender)) {
            return List.of();
        }

        if (!hasPermission(sender, metadata)) {
            return List.of();
        }

        Suggests suggests = this.delegate.getSuggests(sender, values);
        int argumentIndex = Math.max(1, arguments.length);
        String current = arguments.length == 0 ? "" : arguments[arguments.length - 1];

        String normalized = current == null
            ? ""
            : current.toLowerCase(java.util.Locale.ROOT);

        return suggests.at(argumentIndex, "")
            .stream()
            .map(value -> VisibilityNames.visibleSuggestion(sender, value))
            .flatMap(java.util.Optional::stream)
            .filter(value -> value.toLowerCase(java.util.Locale.ROOT).startsWith(normalized))
            .distinct()
            .toList();
    }

    private boolean hasPermission(CommandSender sender, CommandMetadata metadata) {
        try {
            return this.permissions.hasPermission(sender, this.permission);
        } catch (RuntimeException exception) {
            this.logger.error("Permission check failed for /{}.", metadata.name());
            this.logger.print(exception);
            return false;
        }
    }

    private boolean supportsSender(CommandMetadata metadata, CommandSender sender) {
        if (metadata.senderTypes().contains(SenderType.ALL)) {
            return true;
        }

        SenderType actual = this.senderResolver.resolve(sender);
        return metadata.senderTypes().contains(actual);
    }
}
