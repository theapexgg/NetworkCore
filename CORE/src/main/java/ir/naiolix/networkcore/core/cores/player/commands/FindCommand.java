package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.CommandSenderView;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "find",
    permission = "",
    description = "Find which network server a player is on.",
    senderTypes = {SenderType.ALL}
)
public final class FindCommand extends BasePlayerCommand {

    private final NetworkCorePlugin plugin;
    private final PlayerNetworkApiService playerService;

    public FindCommand(
        NetworkCorePlugin plugin,
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages,
        PlayerNetworkApiService playerService
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.playerService = playerService;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        VisibilityNames.suggestNetwork(
            sender,
            this.playerService.onlinePlayers(),
            false
        ).forEach(name -> builder.addSuggest(1, name));

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() != 1) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String target = VisibilityNames.lookupName(arguments.getFirst());
        this.playerService.findOnline(target).whenComplete((result, throwable) ->
            this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendResult(sender, target, result, throwable)
            )
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpFind());
    }

    private void sendResult(
        CommandSender sender,
        String target,
        Optional<NetworkPlayerSnapshot> result,
        Throwable throwable
    ) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (result.isEmpty()) {
            messageService().send(
                sender,
                settings().messages().findOffline(),
                Map.of("player", target)
            );
            return;
        }

        NetworkPlayerSnapshot snapshot = result.get();

        if (!canSee(sender, snapshot)) {
            messageService().send(
                sender,
                settings().messages().findOffline(),
                Map.of("player", target)
            );
            return;
        }

        messageService().send(
            sender,
            settings().messages().findOnline(),
            Map.of(
                "player",
                VisibilityNames.visibleName(snapshot.uniqueId(), snapshot.name()),
                "server",
                PlayerCore.getInstance().servers().displayName(snapshot.serverId())
            )
        );
    }

    private boolean canSee(CommandSender sender, NetworkPlayerSnapshot snapshot) {
        UtilityCore core = UtilityCore.current();

        if (core == null || core.visibility() == null) {
            return true;
        }

        return core.visibility().canSee(new CommandSenderView(sender), snapshot.uniqueId());
    }
}
