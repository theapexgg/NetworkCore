package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.WeatherType;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "pweather",
    permission = "networkcore.utility.pweather",
    description = "Set your personal weather.",
    senderTypes = {SenderType.PLAYER}
)
public final class PersonalWeatherCommand extends BaseUtilityCommand {

    public PersonalWeatherCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().personalWeather(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player player = (Player) sender;
        String weather = arguments.get(0).toLowerCase();

        if (weather.equals("reset")) {
            player.resetPlayerWeather();
            messages().send(sender, settings().messages().personalWeatherReset());
            return;
        }

        if (weather.equals("clear")) {
            player.setPlayerWeather(WeatherType.CLEAR);
        } else if (weather.equals("rain") || weather.equals("storm")) {
            player.setPlayerWeather(WeatherType.DOWNFALL);
        } else {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        messages().send(sender, settings().messages().personalWeather(), Map.of(
            "weather",
            weather
        ));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "clear")
            .addSuggest(1, "rain")
            .addSuggest(1, "reset")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpPweather());
    }
}
