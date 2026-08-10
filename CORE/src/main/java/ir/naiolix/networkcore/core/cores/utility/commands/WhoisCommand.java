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
    name = "whois",
    permission = "networkcore.utility.whois",
    description = "Show basic player information.",
    senderTypes = {SenderType.ALL}
)
public final class WhoisCommand extends BaseUtilityCommand {

    public WhoisCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().whois(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Player> target = targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Player player = target.get();
        messages().send(sender, settings().messages().whois(), Map.of(
            "player", player.getName(),
            "health", Integer.toString((int) Math.ceil(player.getHealth())),
            "food", Integer.toString(player.getFoodLevel()),
            "world", player.getWorld().getName(),
            "mode", player.getGameMode().name().toLowerCase()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().invalidArgument());
    }
}
