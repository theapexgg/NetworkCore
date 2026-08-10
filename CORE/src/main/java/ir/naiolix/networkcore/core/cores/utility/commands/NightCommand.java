package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "night",
    permission = "networkcore.utility.time.night",
    description = "Set the current world time to night.",
    senderTypes = {SenderType.PLAYER}
)
public final class NightCommand extends BaseUtilityCommand {

    public NightCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().night(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        World world = ((Player) sender).getWorld();
        world.setTime(13000L);
        messages().send(sender, settings().messages().time(), Map.of(
            "world", world.getName(),
            "time", "night"
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().time(), Map.of(
            "world", "world",
            "time", "night"
        ));
    }
}
