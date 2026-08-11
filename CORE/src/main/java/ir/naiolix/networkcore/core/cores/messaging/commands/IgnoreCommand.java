package ir.naiolix.networkcore.core.cores.messaging.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.service.PrivateMessageService;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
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
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

@CommandSpec(
    name = "ignore",
    permission = "",
    description = "Toggle private-message ignores.",
    senderTypes = {SenderType.PLAYER}
)
public final class IgnoreCommand extends BaseMessagingCommand {

    private final NetworkCorePlugin plugin;
    private final PlayerNetworkApiService playerService;
    private final PrivateMessageService messageService;

    public IgnoreCommand(
        NetworkCorePlugin plugin,
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages,
        PlayerNetworkApiService playerService,
        PrivateMessageService messageService
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.playerService = playerService;
        this.messageService = messageService;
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

        Player player = (Player) sender;
        resolveTarget(arguments.getFirst()).whenComplete((target, throwable) -> {
            if (throwable != null || target.isEmpty()) {
                this.plugin.getServer().getScheduler().runTask(
                    this.plugin,
                    () -> messageService().send(sender, settings().messages().playerNotFound())
                );
                return;
            }

            toggle(player, target.get());
        });
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpIgnore());
    }

    private CompletionStage<Optional<NetworkPlayerActivity>> resolveTarget(String input) {
        String lookup = VisibilityNames.lookupName(input);
        return this.playerService.findOnline(lookup).thenCompose(online -> {
            NetworkPlayerSnapshot snapshot = online.orElse(null);

            if (snapshot != null) {
                NetworkPlayerActivity activity = new NetworkPlayerActivity(
                    snapshot.uniqueId(),
                    snapshot.name(),
                    snapshot.serverId(),
                    snapshot.updatedAt(),
                    null,
                    true,
                    0,
                    1,
                    0,
                    1,
                    ir.naiolix.networkcore.api.player.NetworkPlayerGlobals.empty()
                );
                return CompletableFuture.completedFuture(Optional.of(activity));
            }

            return this.playerService.findActivity(lookup);
        });
    }

    private void toggle(Player player, NetworkPlayerActivity target) {
        UUID playerId = player.getUniqueId();
        UUID targetId = target.uniqueId();

        if (playerId.equals(targetId)) {
            this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> messageService().send(player, settings().messages().selfMessage())
            );
            return;
        }

        this.messageService.isIgnoring(playerId, targetId).thenCompose(ignored -> ignored
            ? this.messageService.unignore(playerId, targetId).thenApply(changed -> false)
            : this.messageService.ignore(
                playerId,
                player.getName(),
                targetId,
                target.name()
            ).thenApply(changed -> true)
        ).whenComplete((added, throwable) -> this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> sendToggleResult(player, target.name(), added, throwable)
        ));
    }

    private void sendToggleResult(
        CommandSender sender,
        String targetName,
        Boolean added,
        Throwable throwable
    ) {
        if (throwable != null || added == null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        String template = added
            ? settings().messages().ignoreAdded()
            : settings().messages().ignoreRemoved();
        messageService().send(sender, template, Map.of("player", targetName));
    }
}
