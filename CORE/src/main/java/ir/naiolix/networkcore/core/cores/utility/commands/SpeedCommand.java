package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "speed",
    permission = "networkcore.utility.speed",
    description = "Set walk or fly speed.",
    senderTypes = {SenderType.ALL}
)
public final class SpeedCommand extends BaseUtilityCommand {

    public SpeedCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().speed(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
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

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpSpeed());
    }

    private void apply(CommandSender sender, Player target, int speed) {
        float scaled = Math.max(0.1F, Math.min(1.0F, speed / 10.0F));
        String type = target.isFlying() || target.getAllowFlight() ? "fly" : "walk";

        if ("fly".equals(type)) {
            target.setFlySpeed(scaled);
        } else {
            target.setWalkSpeed(scaled);
        }

        messages().send(sender, settings().messages().speed(), Map.of(
            "player", target.getName(),
            "type", type,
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
