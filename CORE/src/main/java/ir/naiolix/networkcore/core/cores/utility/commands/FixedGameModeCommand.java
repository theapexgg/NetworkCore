package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandState;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class FixedGameModeCommand extends BaseUtilityCommand {

    private final GameMode mode;

    protected FixedGameModeCommand(
        Supplier<UtilitySettings> settings,
        Function<UtilitySettings, UtilityCommandState> state,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        GameMode mode
    ) {
        super(settings, state, messages, targets);
        this.mode = mode;
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Optional<Player> target = arguments.isEmpty()
            ? self(sender)
            : targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Player player = target.get();
        player.setGameMode(this.mode);
        messages().send(sender, settings().messages().gamemode(), Map.of(
            "player", player.getName(),
            "mode", this.mode.name().toLowerCase()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpGamemode());
    }

    private Optional<Player> self(CommandSender sender) {
        return sender instanceof Player player ? Optional.of(player) : Optional.empty();
    }
}
