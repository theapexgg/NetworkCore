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
    name = "exp",
    permission = "networkcore.utility.exp",
    description = "Change a player's experience levels.",
    senderTypes = {SenderType.ALL}
)
public final class ExpCommand extends BaseUtilityCommand {

    public ExpCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().exp(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        int amount = parseAmount(arguments.get(0));

        if (amount == Integer.MIN_VALUE || invalidAmount(amount)) {
            messages().send(sender, settings().messages().invalidNumber());
            return;
        }

        Optional<Player> target = arguments.size() < 2 && sender instanceof Player player
            ? Optional.of(player)
            : arguments.size() < 2 ? Optional.empty() : targets().resolve(arguments.get(1));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Player player = target.get();
        player.giveExpLevels(amount);
        messages().send(sender, settings().messages().exp(), Map.of(
            "player",
            player.getName(),
            "amount",
            Integer.toString(amount)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpExp());
    }

    private boolean invalidAmount(int amount) {
        return Math.abs(amount) > settings().policy().maxExpLevelChange();
    }

    private int parseAmount(String input) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException exception) {
            return Integer.MIN_VALUE;
        }
    }
}
