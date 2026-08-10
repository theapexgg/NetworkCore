package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "spawn",
    permission = "networkcore.utility.spawn",
    description = "Teleport to the current world's spawn.",
    senderTypes = {SenderType.PLAYER}
)
public final class SpawnCommand extends BaseUtilityCommand {

    public SpawnCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().spawn(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        player.teleport(player.getWorld().getSpawnLocation());
        messages().send(sender, settings().messages().spawn());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().spawn());
    }
}
