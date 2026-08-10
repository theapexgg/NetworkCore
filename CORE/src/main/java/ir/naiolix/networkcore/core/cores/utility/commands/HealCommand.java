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
    name = "heal",
    permission = "networkcore.utility.heal",
    description = "Heal yourself or another player.",
    senderTypes = {SenderType.ALL}
)
public final class HealCommand extends BaseUtilityCommand {

    public HealCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().heal(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Optional<Player> target = arguments.isEmpty()
            ? self(sender)
            : targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Player player = target.get();
        player.setHealth(player.getMaxHealth());
        player.setFireTicks(0);
        player.setRemainingAir(player.getMaximumAir());
        messages().send(sender, settings().messages().healed(), Map.of("player", player.getName()));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpHeal());
    }

    private Optional<Player> self(CommandSender sender) {
        return sender instanceof Player player ? Optional.of(player) : Optional.empty();
    }
}
