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
import java.util.function.Supplier;

@CommandSpec(
    name = "weather",
    permission = "networkcore.utility.weather",
    description = "Set the current world weather.",
    senderTypes = {SenderType.PLAYER}
)
public final class WeatherCommand extends BaseUtilityCommand {

    public WeatherCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().weather(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        World world = ((Player) sender).getWorld();
        String state = arguments.get(0).toLowerCase();

        switch (state) {
            case "clear", "sun" -> clear(world);
            case "rain" -> rain(world);
            case "storm", "thunder" -> storm(world);
            default -> {
                failed(sender, arguments, Failed.INVALID_ARGUMENT);
                return;
            }
        }

        messages().send(sender, settings().messages().weather(), Map.of(
            "world", world.getName(),
            "weather", state
        ));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "clear")
            .addSuggest(1, "rain")
            .addSuggest(1, "storm")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpWeather());
    }

    private void clear(World world) {
        world.setStorm(false);
        world.setThundering(false);
        world.setWeatherDuration(6000);
    }

    private void rain(World world) {
        world.setStorm(true);
        world.setThundering(false);
        world.setWeatherDuration(6000);
    }

    private void storm(World world) {
        world.setStorm(true);
        world.setThundering(true);
        world.setWeatherDuration(6000);
    }
}
