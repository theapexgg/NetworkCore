package ir.naiolix.networkcore.core.cores.staff.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.api.staff.StaffMessageResult;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.core.cores.staff.util.CommandSenderIdentity;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

abstract class StaffChannelCommand extends BaseStaffCommand {

    private final NetworkCorePlugin plugin;
    private final StaffChannel channel;

    StaffChannelCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service,
        StaffChannel channel
    ) {
        super(settings, service);
        this.plugin = plugin;
        this.channel = channel;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        CommandSenderIdentity identity = CommandSenderIdentity.resolve(sender);
        String message = String.join(" ", arguments);

        service().publish(this.channel, identity.uniqueId(), identity.name(), message)
            .whenComplete((result, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendResult(sender, result, throwable)
            ));
    }

    private void sendResult(
        CommandSender sender,
        StaffMessageResult result,
        Throwable throwable
    ) {
        if (throwable != null) {
            service().sendLocal(sender, settings().messages().error());
            return;
        }

        switch (result) {
            case SENT -> sendSuccess(sender);
            case NO_PERMISSION -> service().sendLocal(sender, settings().messages().noPermission());
            case RATE_LIMITED -> service().sendLocal(sender, settings().messages().rateLimited());
            case EMPTY_MESSAGE -> service().sendLocal(sender, settings().messages().emptyMessage());
            case TRANSPORT_UNAVAILABLE -> service().sendLocal(
                sender,
                settings().messages().transportUnavailable()
            );
            case FAILED -> service().sendLocal(sender, settings().messages().error());
        }
    }

    private void sendSuccess(CommandSender sender) {
        if (this.channel == StaffChannel.HELPOP) {
            service().sendLocal(sender, settings().messages().helpopSent());
        }
    }
}
