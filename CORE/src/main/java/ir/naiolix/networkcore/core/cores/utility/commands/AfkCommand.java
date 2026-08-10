package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.AfkService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "afk",
    permission = "networkcore.utility.afk",
    description = "Toggle AFK state.",
    senderTypes = {SenderType.PLAYER}
)
public final class AfkCommand extends BaseUtilityCommand {

    private final AfkService afkService;

    public AfkCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        AfkService afkService
    ) {
        super(settings, value -> value.commands().afk(), messages, targets);
        this.afkService = afkService;
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        boolean enabled = this.afkService.toggle(player.getUniqueId());
        String message = enabled
            ? settings().messages().afkEnabled()
            : settings().messages().afkDisabled();

        messages().send(sender, message, Map.of("player", player.getName()));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpAfk());
    }
}
