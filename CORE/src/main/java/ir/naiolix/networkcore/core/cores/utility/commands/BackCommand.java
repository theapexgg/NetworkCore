package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.BackService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "back",
    permission = "networkcore.utility.back",
    description = "Return to your previous location.",
    senderTypes = {SenderType.PLAYER}
)
public final class BackCommand extends BaseUtilityCommand {

    private final BackService back;

    public BackCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        BackService back
    ) {
        super(settings, value -> value.commands().back(), messages, targets);
        this.back = back;
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        Optional<Location> location = this.back.previous(player);

        if (location.isEmpty()) {
            messages().send(sender, settings().messages().backNone());
            return;
        }

        player.teleport(location.get());
        messages().send(sender, settings().messages().back());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().back());
    }
}
