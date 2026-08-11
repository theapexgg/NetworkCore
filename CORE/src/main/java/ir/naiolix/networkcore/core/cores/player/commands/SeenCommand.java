package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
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
    name = "seen",
    permission = "",
    description = "Show last known network activity for a player.",
    senderTypes = {SenderType.ALL}
)
public final class SeenCommand extends BasePlayerCommand {

    private final NetworkCorePlugin plugin;
    private final PlayerNetworkApiService playerService;

    public SeenCommand(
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
        this.playerService.findActivity(target).whenComplete((result, throwable) ->
            this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendResult(sender, target, result, throwable)
            )
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpSeen());
    }

    private void sendResult(
        CommandSender sender,
        String target,
        Optional<NetworkPlayerActivity> result,
        Throwable throwable
    ) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (result.isEmpty()) {
            messageService().send(sender, settings().messages().playerNotFound());
            return;
        }

        NetworkPlayerActivity activity = result.get();
        boolean publiclyOnline = activity.online()
            && VisibilityNames.canSee(sender, activity.uniqueId());
        Map<String, String> replacements = Map.of(
            "player", VisibilityNames.visibleName(activity.uniqueId(), activity.name()),
            "server", PlayerCore.getInstance().servers().displayName(activity.lastKnownServer()),
            "login", messageService().formatInstant(activity.lastLogin()),
            "logout", messageService().formatInstant(activity.lastLogout())
        );
        String template = publiclyOnline
            ? settings().messages().seenOnline()
            : settings().messages().seenOffline();

        messageService().send(sender, template, replacements);
    }
}
