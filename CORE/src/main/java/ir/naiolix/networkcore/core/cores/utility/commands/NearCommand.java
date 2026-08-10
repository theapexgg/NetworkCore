package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "near",
    permission = "networkcore.utility.near",
    description = "Show nearby players.",
    senderTypes = {SenderType.PLAYER}
)
public final class NearCommand extends BaseUtilityCommand {

    public NearCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().near(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        double radius = settings().policy().nearRadius();
        List<String> nearby = player.getWorld().getPlayers().stream()
            .filter(other -> !other.getUniqueId().equals(player.getUniqueId()))
            .filter(other -> isNear(player, other, radius))
            .map(Player::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();

        if (nearby.isEmpty()) {
            messages().send(sender, settings().messages().nearEmpty(), Map.of(
                "radius", Integer.toString((int) radius)
            ));
            return;
        }

        messages().send(sender, settings().messages().nearList(), Map.of(
            "players", String.join(", ", nearby)
        ));
    }

    private boolean isNear(Player player, Player other, double radius) {
        double limit = radius * radius;

        return other.getLocation().distanceSquared(player.getLocation()) <= limit;
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().nearEmpty(), Map.of("radius", "0"));
    }
}
