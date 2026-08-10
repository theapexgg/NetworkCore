package ir.naiolix.networkcore.core.cores.travel.commands;

import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.menu.TravelMenuService;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "homes",
    permission = "networkcore.travel.homes",
    description = "Open your homes menu.",
    senderTypes = {SenderType.PLAYER}
)
public final class HomesCommand extends BaseTravelCommand {

    private final TravelMenuService menus;

    public HomesCommand(
        Supplier<TravelSettings> settings,
        TravelMessageService messages,
        TravelService travel,
        TravelMenuService menus
    ) {
        super(settings, value -> value.commands().homes(), messages, travel);
        this.menus = menus;
    }

    @Override
    protected void executeTravel(CommandSender sender, List<String> arguments) {
        this.menus.openHomes((Player) sender);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpHome());
    }
}
