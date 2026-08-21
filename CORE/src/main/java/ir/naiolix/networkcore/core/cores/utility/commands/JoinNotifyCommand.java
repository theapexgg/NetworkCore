package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.JoinNotifyService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "joinnotify",
    permission = "networkcore.utility.joinnotify",
    description = "Toggle staff join and leave alerts.",
    senderTypes = {SenderType.PLAYER}
)
public final class JoinNotifyCommand extends BaseUtilityCommand {

    private final JoinNotifyService joinNotify;

    public JoinNotifyCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        JoinNotifyService joinNotify
    ) {
        super(settings, value -> value.commands().joinNotify(), messages, targets);
        this.joinNotify = joinNotify;
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        boolean enabled = this.joinNotify.toggle(player.getUniqueId());
        String message = enabled
            ? settings().messages().joinNotifyEnabled()
            : settings().messages().joinNotifyDisabled();

        messages().send(sender, message);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpJoinNotify());
    }
}
