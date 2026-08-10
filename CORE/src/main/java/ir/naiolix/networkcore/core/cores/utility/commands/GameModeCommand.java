package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "gamemode",
    permission = "networkcore.utility.gamemode",
    description = "Set a player's game mode.",
    senderTypes = {SenderType.ALL}
)
public final class GameModeCommand extends BaseUtilityCommand {

    private final GameModeParser parser;

    public GameModeCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().gamemode(), messages, targets);
        this.parser = new GameModeParser();
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<GameMode> mode = this.parser.parse(arguments.get(0));

        if (mode.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Player> target = arguments.size() >= 2
            ? targets().resolve(arguments.get(1))
            : self(sender);

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        apply(sender, target.get(), mode.get());
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        builder.addSuggest(1, "survival");
        builder.addSuggest(1, "creative");
        builder.addSuggest(1, "adventure");
        builder.addSuggest(1, "spectator");
        builder.addSuggests(2, targets().onlineNames());
        return builder.build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpGamemode());
    }

    private void apply(CommandSender sender, Player target, GameMode mode) {
        target.setGameMode(mode);
        messages().send(sender, settings().messages().gamemode(), Map.of(
            "player", target.getName(),
            "mode", mode.name().toLowerCase()
        ));
    }

    private Optional<Player> self(CommandSender sender) {
        return sender instanceof Player player ? Optional.of(player) : Optional.empty();
    }
}
