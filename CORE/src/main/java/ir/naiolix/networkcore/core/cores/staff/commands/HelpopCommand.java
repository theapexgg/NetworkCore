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
    name = "helpop",
    permission = "",
    description = "Send a help request to online staff.",
    senderTypes = {SenderType.ALL}
)
public final class HelpopCommand extends StaffChannelCommand {

    public HelpopCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service
    ) {
        super(plugin, settings, service, StaffChannel.HELPOP);
    }

    @Override
    public void help(CommandSender sender) {
        service().sendLocal(sender, settings().messages().helpHelpop());
    }
}
