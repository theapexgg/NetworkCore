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
    name = "home",
    permission = "networkcore.travel.home",
    description = "Teleport to one of your homes.",
    senderTypes = {SenderType.PLAYER}
)
public final class HomeCommand extends BaseTravelCommand {

    public HomeCommand(
        Supplier<TravelSettings> settings,
        TravelMessageService messages,
        TravelService travel
    ) {
        super(settings, value -> value.commands().home(), messages, travel);
    }

    @Override
    protected void executeTravel(CommandSender sender, List<String> arguments) {
        String name = arguments.isEmpty() ? "home" : arguments.getFirst();
        travel().home((Player) sender, name);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpHome());
    }
}
