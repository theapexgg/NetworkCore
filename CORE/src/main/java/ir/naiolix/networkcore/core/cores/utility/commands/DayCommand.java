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
    name = "day",
    permission = "networkcore.utility.time.day",
    description = "Set the current world time to day.",
    senderTypes = {SenderType.PLAYER}
)
public final class DayCommand extends BaseUtilityCommand {

    public DayCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().day(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        World world = ((Player) sender).getWorld();
        world.setTime(1000L);
        messages().send(sender, settings().messages().time(), Map.of(
            "world", world.getName(),
            "time", "day"
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().time(), Map.of(
            "world", "world",
            "time", "day"
        ));
    }
}
