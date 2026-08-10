package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;

import java.util.function.Supplier;

@CommandSpec(
    name = "flyspeed",
    permission = "networkcore.utility.flyspeed",
    description = "Set fly speed.",
    senderTypes = {SenderType.ALL}
)
public final class FlySpeedCommand extends BaseSpeedCommand {

    public FlySpeedCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().flySpeed(), messages, targets, "fly");
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpFlySpeed());
    }
}
