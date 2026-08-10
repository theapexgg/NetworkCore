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
import java.util.OptionalLong;
import java.util.function.Supplier;

@CommandSpec(
    name = "ptime",
    permission = "networkcore.utility.ptime",
    description = "Set your personal time.",
    senderTypes = {SenderType.PLAYER}
)
public final class PersonalTimeCommand extends BaseUtilityCommand {

    public PersonalTimeCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().personalTime(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player player = (Player) sender;
        String input = arguments.get(0).toLowerCase();

        if (input.equals("reset")) {
            player.resetPlayerTime();
            messages().send(sender, settings().messages().personalTimeReset());
            return;
        }

        OptionalLong ticks = parseTicks(input);

        if (ticks.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        player.setPlayerTime(ticks.getAsLong(), false);
        messages().send(sender, settings().messages().personalTime(), Map.of("time", input));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "day")
            .addSuggest(1, "noon")
            .addSuggest(1, "night")
            .addSuggest(1, "midnight")
            .addSuggest(1, "reset")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpPtime());
    }

    private OptionalLong parseTicks(String input) {
        return switch (input) {
            case "day" -> OptionalLong.of(1000L);
            case "noon" -> OptionalLong.of(6000L);
            case "night" -> OptionalLong.of(13000L);
            case "midnight" -> OptionalLong.of(18000L);
            default -> parseNumber(input);
        };
    }

    private OptionalLong parseNumber(String input) {
        try {
            return OptionalLong.of(Long.parseLong(input));
        } catch (NumberFormatException exception) {
            return OptionalLong.empty();
        }
    }
}
