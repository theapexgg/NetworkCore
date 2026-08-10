package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "top",
    permission = "networkcore.utility.top",
    description = "Teleport to the highest safe block.",
    senderTypes = {SenderType.PLAYER}
)
public final class TopCommand extends BaseUtilityCommand {

    public TopCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().top(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        Location current = player.getLocation();
        World world = player.getWorld();
        int y = world.getHighestBlockYAt(current) + settings().policy().topExtraY();
        Location destination = new Location(world, current.getX(), y, current.getZ());
        destination.setYaw(current.getYaw());
        destination.setPitch(current.getPitch());
        player.teleport(destination);
        messages().send(sender, settings().messages().top());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().top());
    }
}
