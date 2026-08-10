package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.GameMode;

import java.util.function.Supplier;

@CommandSpec(
    name = "gma",
    permission = "networkcore.utility.gamemode.adventure",
    description = "Set a player's game mode to adventure.",
    senderTypes = {SenderType.ALL}
)
public final class GmaCommand extends FixedGameModeCommand {

    public GmaCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().gma(), messages, targets, GameMode.ADVENTURE);
    }
}
