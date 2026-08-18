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
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "setspawn",
    permission = "networkcore.utility.setspawn",
    description = "Set the current world's spawn.",
    senderTypes = {SenderType.PLAYER}
)
public final class SetSpawnCommand extends BaseUtilityCommand {

    public SetSpawnCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().setSpawn(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        Location location = player.getLocation();
        World world = player.getWorld();
        world.setSpawnLocation(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        messages().send(sender, settings().messages().spawnSet(), Map.of(
            "world", world.getName()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().spawnSet(), Map.of("world", "world"));
    }
}
