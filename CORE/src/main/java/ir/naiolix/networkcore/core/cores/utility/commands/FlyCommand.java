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
    name = "fly",
    permission = "networkcore.utility.fly",
    description = "Toggle flight for a player.",
    senderTypes = {SenderType.ALL}
)
public final class FlyCommand extends BaseUtilityCommand {

    private final ToggleParser parser;

    public FlyCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().fly(), messages, targets);
        this.parser = new ToggleParser();
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Optional<Player> target = resolveTarget(sender, arguments);

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        Optional<Boolean> requested = arguments.isEmpty()
            ? Optional.empty()
            : this.parser.parse(arguments.get(arguments.size() - 1));
        Player player = target.get();
        boolean enabled = requested.orElse(!player.getAllowFlight());
        player.setAllowFlight(enabled);

        if (!enabled) {
            player.setFlying(false);
        }

        messages().send(
            sender,
            enabled ? settings().messages().flyEnabled() : settings().messages().flyDisabled(),
            Map.of("player", player.getName())
        );
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        builder.addSuggests(1, targets().onlineNames());
        builder.addSuggest(1, "on");
        builder.addSuggest(1, "off");
        builder.addSuggest(2, "on");
        builder.addSuggest(2, "off");
        return builder.build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpFly());
    }

    private Optional<Player> resolveTarget(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            return sender instanceof Player player ? Optional.of(player) : Optional.empty();
        }

        if (this.parser.parse(arguments.get(0)).isPresent()) {
            return sender instanceof Player player ? Optional.of(player) : Optional.empty();
        }

        return targets().resolve(arguments.get(0));
    }
}
