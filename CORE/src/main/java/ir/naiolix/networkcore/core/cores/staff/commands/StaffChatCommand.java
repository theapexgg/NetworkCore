package ir.naiolix.networkcore.core.cores.staff.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;

import java.util.function.Supplier;

@CommandSpec(
    name = "staffchat",
    permission = "networkcore.staff.chat",
    description = "Send a global staff chat message.",
    senderTypes = {SenderType.ALL}
)
public final class StaffChatCommand extends StaffChannelCommand {

    public StaffChatCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service
    ) {
        super(plugin, settings, service, StaffChannel.STAFF);
    }

    @Override
    public void help(CommandSender sender) {
        service().sendLocal(sender, settings().messages().helpStaffChat());
    }
}
