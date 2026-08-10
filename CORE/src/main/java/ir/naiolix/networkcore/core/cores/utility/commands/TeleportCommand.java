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
    name = "tp",
    permission = "networkcore.utility.teleport",
    description = "Teleport to a player or teleport one player to another.",
    senderTypes = {SenderType.ALL}
)
public final class TeleportCommand extends BaseUtilityCommand {

    public TeleportCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().teleport(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        if (arguments.size() == 1) {
            teleportSelf(sender, arguments);
            return;
        }

        teleportOther(sender, arguments);
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggests(1, targets().onlineNames())
            .addSuggests(2, targets().onlineNames())
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpTeleport());
    }

    private void teleportSelf(CommandSender sender, List<String> arguments) {
        if (!(sender instanceof Player player)) {
            failed(sender, arguments, Failed.SENDER_NOT_SUPPORTED);
            return;
        }

        Optional<Player> target = targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        player.teleport(target.get().getLocation());
        messages().send(sender, settings().messages().teleported(), Map.of(
            "player", target.get().getName()
        ));
    }

    private void teleportOther(CommandSender sender, List<String> arguments) {
        Optional<Player> source = targets().resolve(arguments.get(0));
        Optional<Player> target = targets().resolve(arguments.get(1));

        if (source.isEmpty() || target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        source.get().teleport(target.get().getLocation());
        messages().send(sender, settings().messages().teleported(), Map.of(
            "player", source.get().getName()
        ));
    }
}
