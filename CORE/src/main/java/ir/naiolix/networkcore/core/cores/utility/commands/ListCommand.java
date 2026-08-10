package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "list",
    permission = "networkcore.utility.list",
    description = "Show online players on this backend.",
    senderTypes = {SenderType.ALL}
)
public final class ListCommand extends BaseUtilityCommand {

    public ListCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().list(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        List<String> players = Bukkit.getOnlinePlayers().stream()
            .map(Player::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
        messages().send(sender, settings().messages().list(), Map.of(
            "count", Integer.toString(players.size()),
            "players", players.isEmpty() ? "none" : String.join(", ", players)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().list(), Map.of(
            "count", "0",
            "players", "none"
        ));
    }
}
