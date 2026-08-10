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
    name = "adminchat",
    permission = "networkcore.staff.adminchat",
    description = "Send a global admin chat message.",
    senderTypes = {SenderType.ALL}
)
public final class AdminChatCommand extends StaffChannelCommand {

    public AdminChatCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service
    ) {
        super(plugin, settings, service, StaffChannel.ADMIN);
    }

    @Override
    public void help(CommandSender sender) {
        service().sendLocal(sender, settings().messages().helpAdminChat());
    }
}
