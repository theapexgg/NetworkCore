package ir.naiolix.networkcore.core.cores.grant.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.grant.GrantRequest;
import ir.naiolix.networkcore.api.grant.GrantResult;
import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantMenuService;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantRankOption;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantRankRegistry;
import ir.naiolix.networkcore.core.cores.grant.message.GrantMessageService;
import ir.naiolix.networkcore.core.cores.grant.model.GrantTarget;
import ir.naiolix.networkcore.core.cores.grant.service.GrantServiceImpl;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "grant",
    permission = "networkcore.grant.use",
    description = "Grant a LuckPerms rank to a player.",
    senderTypes = {SenderType.PLAYER}
)
public final class GrantCommand extends BaseGrantCommand {

    private final NetworkCorePlugin plugin;
    private final Supplier<GrantSettings> settings;
    private final GrantTargetResolver targetResolver;
    private final GrantRankRegistry ranks;
    private final GrantServiceImpl service;
    private final GrantMenuService menus;

    public GrantCommand(
        NetworkCorePlugin plugin,
        Supplier<GrantSettings> settings,
        GrantMessageService messages,
        GrantTargetResolver targetResolver,
        GrantRankRegistry ranks,
        GrantServiceImpl service,
        GrantMenuService menus
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.settings = settings;
        this.targetResolver = targetResolver;
        this.ranks = ranks;
        this.service = service;
        this.menus = menus;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() <= 1) {
            VisibilityNames.suggestNetwork(
                sender,
                PlayerCore.getInstance().players().onlinePlayers(),
                false
            ).forEach(name -> builder.addSuggest(1, name));
            VisibilityNames.suggestLocal(sender, false)
                .forEach(name -> builder.addSuggest(1, name));
            return builder.build();
        }

        if (arguments.size() == 2) {
            this.ranks.ranks().forEach(rank -> builder.addSuggest(2, rank.groupName()));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player player = (Player) sender;
        this.targetResolver.resolve(arguments.getFirst()).whenComplete((target, throwable) ->
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || target == null || target.isEmpty()) {
                    failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
                    return;
                }

                handleResolved(player, target.get(), arguments);
            })
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpGrant());
    }

    private void handleResolved(Player player, GrantTarget target, List<String> arguments) {
        if (arguments.size() == 1) {
            this.menus.open(player, target);
            return;
        }

        GrantRankOption rank = this.ranks.find(arguments.get(1)).orElse(null);

        if (rank == null) {
            messageService().send(player, settings().messages().groupNotAllowed());
            return;
        }

        if (!canGrant(player, rank)) {
            messageService().send(player, settings().messages().rankNoPermission(), Map.of(
                "rank",
                rank.displayName()
            ));
            return;
        }

        Duration duration = parseDuration(arguments);
        String reason = reason(arguments);
        grant(player, target, rank, duration, reason);
    }

    public void grant(
        Player issuer,
        GrantTarget target,
        GrantRankOption rank,
        Duration duration,
        String reason
    ) {
        if (!canGrant(issuer, rank)) {
            messageService().send(issuer, settings().messages().rankNoPermission(), Map.of(
                "rank",
                rank.displayName()
            ));
            return;
        }

        Instant expiresAt = duration == null || duration.isZero()
            ? null
            : Instant.now().plus(duration);
        GrantRequest request = new GrantRequest(
            target.uniqueId(),
            target.name(),
            issuer.getUniqueId(),
            issuer.getName(),
            rank.groupName(),
            expiresAt,
            reason == null || reason.isBlank() ? settings().policy().defaultReason() : reason,
            NetworkCore.getInstance().service().localServer().nodeId()
        );

        this.service.grant(request).whenComplete((result, throwable) ->
            Bukkit.getScheduler().runTask(this.plugin, () ->
                finish(issuer, target, rank, request, result, throwable)
            )
        );
    }

    private void finish(
        Player issuer,
        GrantTarget target,
        GrantRankOption rank,
        GrantRequest request,
        GrantResult result,
        Throwable throwable
    ) {
        if (throwable != null || result == null || result == GrantResult.FAILED) {
            messageService().send(issuer, settings().messages().error());
            return;
        }

        if (result == GrantResult.GROUP_NOT_ALLOWED) {
            messageService().send(issuer, settings().messages().groupNotAllowed());
            return;
        }

        messageService().send(issuer, settings().messages().granted(), Map.of(
            "rank",
            rank.displayName(),
            "player",
            target.name(),
            "duration",
            messageService().describe(request.expiresAt()),
            "reason",
            request.reason()
        ));
    }

    private boolean canGrant(Player player, GrantRankOption rank) {
        String permission = rank.permission();
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    private Duration parseDuration(List<String> arguments) {
        if (arguments.size() < 3) {
            return this.settings.get().policy().defaultDuration();
        }

        return DurationParser.parse(arguments.get(2))
            .orElse(this.settings.get().policy().defaultDuration());
    }

    private String reason(List<String> arguments) {
        if (arguments.size() < 4) {
            return this.settings.get().policy().defaultReason();
        }

        return String.join(" ", arguments.subList(3, arguments.size()));
    }
}
