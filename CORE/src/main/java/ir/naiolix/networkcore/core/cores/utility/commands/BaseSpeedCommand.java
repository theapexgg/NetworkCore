package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandState;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class BaseSpeedCommand extends BaseUtilityCommand {

    private final String type;

    protected BaseSpeedCommand(
        Supplier<UtilitySettings> settings,
        Function<UtilitySettings, UtilityCommandState> commandState,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        String type
    ) {
        super(settings, commandState, messages, targets);
        this.type = type;
    }

    @Override
    public final void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Integer> speed = parseSpeed(arguments.get(0));

        if (speed.isEmpty()) {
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

        apply(sender, target.get(), speed.get());
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        builder.addSuggest(1, "1");
        builder.addSuggest(1, "5");
        builder.addSuggest(1, "10");
        builder.addSuggests(2, targets().onlineNames());
        return builder.build();
    }

    private void apply(CommandSender sender, Player target, int speed) {
        float scaled = Math.max(0.1F, Math.min(1.0F, speed / 10.0F));

        if ("fly".equals(this.type)) {
            target.setFlySpeed(scaled);
        } else {
            target.setWalkSpeed(scaled);
        }

        messages().send(sender, settings().messages().speed(), Map.of(
            "player", target.getName(),
            "type", this.type,
            "speed", Integer.toString(speed)
        ));
    }

    private Optional<Integer> parseSpeed(String input) {
        try {
            int value = Integer.parseInt(input);
            int max = settings().policy().maxSpeed();

            if (value < 1 || value > max) {
                return Optional.empty();
            }

            return Optional.of(value);
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Player> self(CommandSender sender) {
        return sender instanceof Player player ? Optional.of(player) : Optional.empty();
    }
}
