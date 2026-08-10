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
    name = "setspawn",
    permission = "networkcore.travel.setspawn",
    description = "Set the network spawn.",
    senderTypes = {SenderType.PLAYER}
)
public final class SetSpawnCommand extends BaseTravelCommand {

    public SetSpawnCommand(
        Supplier<TravelSettings> settings,
        TravelMessageService messages,
        TravelService travel
    ) {
        super(settings, value -> value.commands().setSpawn(), messages, travel);
    }

    @Override
    protected void executeTravel(CommandSender sender, List<String> arguments) {
        travel().setSpawn((Player) sender);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().spawnSet());
    }
}
