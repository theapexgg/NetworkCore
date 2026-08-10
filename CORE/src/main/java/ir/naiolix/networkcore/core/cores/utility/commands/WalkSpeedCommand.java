package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;

import java.util.function.Supplier;

@CommandSpec(
    name = "walkspeed",
    permission = "networkcore.utility.walkspeed",
    description = "Set walk speed.",
    senderTypes = {SenderType.ALL}
)
public final class WalkSpeedCommand extends BaseSpeedCommand {

    public WalkSpeedCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().walkSpeed(), messages, targets, "walk");
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpWalkSpeed());
    }
}
