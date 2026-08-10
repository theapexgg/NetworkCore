package ir.naiolix.networkcore.core.cores.travel.commands;

import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "delhome",
    permission = "networkcore.travel.delhome",
    description = "Delete one of your homes.",
    senderTypes = {SenderType.PLAYER}
)
public final class DeleteHomeCommand extends BaseTravelCommand {

    public DeleteHomeCommand(
        Supplier<TravelSettings> settings,
        TravelMessageService messages,
        TravelService travel
    ) {
        super(settings, value -> value.commands().deleteHome(), messages, travel);
    }

    @Override
    protected void executeTravel(CommandSender sender, List<String> arguments) {
        if (arguments.size() != 1) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        travel().deleteHome((Player) sender, arguments.getFirst());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpDeleteHome());
    }
}
