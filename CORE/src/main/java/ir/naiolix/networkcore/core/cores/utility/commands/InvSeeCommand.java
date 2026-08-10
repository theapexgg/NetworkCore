package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.menus.InvSeeMenuService;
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
    name = "invsee",
    permission = "networkcore.utility.invsee",
    description = "Open a player's inventory.",
    senderTypes = {SenderType.PLAYER}
)
public final class InvSeeCommand extends BaseUtilityCommand {

    private final InvSeeMenuService menus;

    public InvSeeCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        InvSeeMenuService menus
    ) {
        super(settings, value -> value.commands().invsee(), messages, targets);
        this.menus = menus;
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

        Player viewer = (Player) sender;
        Player player = target.get();
        this.menus.open(viewer, player);
        messages().send(sender, settings().messages().invsee(), Map.of("player", player.getName()));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpInvsee());
    }
}
