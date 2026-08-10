package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "extinguish",
    permission = "networkcore.utility.extinguish",
    description = "Extinguish a player.",
    senderTypes = {SenderType.ALL}
)
public final class ExtinguishCommand extends BaseUtilityCommand {

    public ExtinguishCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().extinguish(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Optional<Player> target = arguments.isEmpty() && sender instanceof Player player
            ? Optional.of(player)
            : arguments.isEmpty() ? Optional.empty() : targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Player player = target.get();
        player.setFireTicks(0);
        messages().send(sender, settings().messages().extinguished(), Map.of(
            "player",
            player.getName()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().extinguished(), Map.of("player", "player"));
    }
}
