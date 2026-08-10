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
    name = "burn",
    permission = "networkcore.utility.burn",
    description = "Set a player on fire.",
    senderTypes = {SenderType.ALL}
)
public final class BurnCommand extends BaseUtilityCommand {

    public BurnCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().burn(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Player> target = targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        int seconds = arguments.size() < 2
            ? settings().policy().defaultBurnSeconds()
            : parseSeconds(arguments.get(1));

        if (seconds < 1) {
            messages().send(sender, settings().messages().invalidNumber());
            return;
        }

        Player player = target.get();
        player.setFireTicks(seconds * 20);
        messages().send(sender, settings().messages().burned(), Map.of(
            "player",
            player.getName(),
            "seconds",
            Integer.toString(seconds)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpBurn());
    }

    private int parseSeconds(String input) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
