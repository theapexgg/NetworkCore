package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "time",
    permission = "networkcore.utility.time",
    description = "Set the current world time.",
    senderTypes = {SenderType.PLAYER}
)
public final class TimeCommand extends BaseUtilityCommand {

    public TimeCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().time(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Long> time = parse(arguments.get(0));

        if (time.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        World world = ((Player) sender).getWorld();
        world.setTime(time.get());
        messages().send(sender, settings().messages().time(), Map.of(
            "world", world.getName(),
            "time", arguments.get(0)
        ));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "day")
            .addSuggest(1, "night")
            .addSuggest(1, "noon")
            .addSuggest(1, "midnight")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpTime());
    }

    private Optional<Long> parse(String value) {
        return switch (value.toLowerCase()) {
            case "day" -> Optional.of(1000L);
            case "noon" -> Optional.of(6000L);
            case "night" -> Optional.of(13000L);
            case "midnight" -> Optional.of(18000L);
            default -> parseNumber(value);
        };
    }

    private Optional<Long> parseNumber(String value) {
        try {
            return Optional.of(Long.parseLong(value));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
