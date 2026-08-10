package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.GameMode;

import java.util.function.Supplier;

@CommandSpec(
    name = "gmsp",
    permission = "networkcore.utility.gamemode.spectator",
    description = "Set a player's game mode to spectator.",
    senderTypes = {SenderType.ALL}
)
public final class GmspCommand extends FixedGameModeCommand {

    public GmspCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().gmsp(), messages, targets, GameMode.SPECTATOR);
    }
}
