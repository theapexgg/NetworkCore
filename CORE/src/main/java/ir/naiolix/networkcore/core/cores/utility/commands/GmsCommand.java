package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.GameMode;

import java.util.function.Supplier;

@CommandSpec(
    name = "gms",
    permission = "networkcore.utility.gamemode.survival",
    description = "Set a player's game mode to survival.",
    senderTypes = {SenderType.ALL}
)
public final class GmsCommand extends FixedGameModeCommand {

    public GmsCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().gms(), messages, targets, GameMode.SURVIVAL);
    }
}
