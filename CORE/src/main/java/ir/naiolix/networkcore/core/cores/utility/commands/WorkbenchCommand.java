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
    name = "workbench",
    permission = "networkcore.utility.workbench",
    description = "Open a crafting table.",
    senderTypes = {SenderType.PLAYER}
)
public final class WorkbenchCommand extends BaseUtilityCommand {

    public WorkbenchCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().workbench(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        player.openWorkbench(null, true);
        messages().send(sender, settings().messages().workbench());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().workbench());
    }
}
