package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentResult;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public abstract class AbstractRevokePunishmentCommand extends BasePunishmentCommand {

    private final NetworkCorePlugin plugin;
    private final PunishmentServiceImpl service;
    private final CommandTargetResolver targetResolver;
    private final PunishmentType type;
    private final boolean allowIpTarget;

    protected AbstractRevokePunishmentCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentType type,
        boolean allowIpTarget
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.service = service;
        this.targetResolver = targetResolver;
        this.type = type;
        this.allowIpTarget = allowIpTarget;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        VisibilityNames.suggestNetwork(
            sender,
            PlayerCore.getInstance().players().onlinePlayers(),
            false
        ).forEach(name -> builder.addSuggest(1, name));

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String reason = arguments.size() < 2
            ? "Manual Revoke"
            : String.join(" ", arguments.subList(1, arguments.size()));
        this.targetResolver.resolve(arguments.get(0), this.allowIpTarget)
            .whenComplete((target, throwable) -> {
                if (throwable != null || target.isEmpty()) {
                    sendSync(sender, settings().messages().playerNotFound());
                    return;
                }

                revoke(sender, target.get(), reason);
            });
    }

    protected abstract String helpMessage();

    private void revoke(CommandSender sender, CommandTarget target, String reason) {
        this.service.revoke(
            this.type,
            target.type(),
            target.key(),
            issuerId(sender),
            issuerName(sender),
            reason
        ).whenComplete((result, throwable) -> this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> sendResult(sender, target, result, throwable)
        ));
    }

    private void sendResult(
        CommandSender sender,
        CommandTarget target,
        PunishmentResult result,
        Throwable throwable
    ) {
        if (throwable != null || result == null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (result == PunishmentResult.REVOKED) {
            messageService().send(sender, settings().messages().punishmentRevoked(), Map.of(
                "type", this.type.name().toLowerCase(Locale.ROOT),
                "target", target.input()
            ));
            return;
        }

        if (result == PunishmentResult.NOT_ACTIVE) {
            messageService().send(sender, settings().messages().notActive(), Map.of(
                "type", this.type.name().toLowerCase(Locale.ROOT)
            ));
            return;
        }

        messageService().send(sender, settings().messages().error());
    }

    private String issuerName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private UUID issuerId(CommandSender sender) {
        if (sender instanceof Player player) {
            return player.getUniqueId();
        }

        return java.util.Optional.<UUID>empty().orElse(null);
    }

    private void sendSync(CommandSender sender, String message) {
        this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> messageService().send(sender, message)
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, helpMessage());
    }
}
