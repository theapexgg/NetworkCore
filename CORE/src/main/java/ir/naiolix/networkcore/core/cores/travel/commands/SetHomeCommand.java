package ir.naiolix.networkcore.core.cores.travel.commands;

import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "sethome",
    permission = "networkcore.travel.sethome",
    description = "Set a home at your current location.",
    senderTypes = {SenderType.PLAYER}
)
public final class SetHomeCommand extends BaseTravelCommand {

    public SetHomeCommand(
        Supplier<TravelSettings> settings,
        TravelMessageService messages,
        TravelService travel
    ) {
        super(settings, value -> value.commands().setHome(), messages, travel);
    }

    @Override
    protected void executeTravel(CommandSender sender, List<String> arguments) {
        String name = arguments.isEmpty() ? "home" : arguments.getFirst();
        travel().setHome((Player) sender, name);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpSetHome());
    }
}
