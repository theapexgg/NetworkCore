package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "history",
    permission = "networkcore.punishment.history",
    description = "Open a player's punishment history.",
    senderTypes = {SenderType.ALL}
)
public class HistoryCommand extends BasePunishmentCommand {

    private final NetworkCorePlugin plugin;
    private final PunishmentServiceImpl service;
    private final CommandTargetResolver targetResolver;
    private final PunishmentMenuService menus;

    public HistoryCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentMenuService menus
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.service = service;
        this.targetResolver = targetResolver;
        this.menus = menus;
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
        if (arguments.size() != 1) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        this.targetResolver.resolve(arguments.getFirst(), false)
            .whenComplete((target, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> handleResolved(sender, arguments.getFirst(), target.orElse(null), throwable)
            ));
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpHistory());
    }

    private void handleResolved(
        CommandSender sender,
        String input,
        CommandTarget target,
        Throwable throwable
    ) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (target == null) {
            messageService().send(sender, settings().messages().playerNotFound());
            return;
        }

        if (sender instanceof Player player) {
            this.menus.openHistory(player, target);
            messageService().send(player, settings().messages().guiOpened(), Map.of(
                "menu",
                "history",
                "player",
                target.name()
            ));
            return;
        }

        sendConsoleHistory(sender, input, target);
    }

    private void sendConsoleHistory(CommandSender sender, String input, CommandTarget target) {
        this.service.history(target.uniqueId(), settings().policy().historyLimit())
            .whenComplete((records, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendTextResult(sender, input, target.name(), records, throwable)
            ));
    }

    private void sendTextResult(
        CommandSender sender,
        String input,
        String name,
        List<PunishmentRecord> records,
        Throwable throwable
    ) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (records == null || records.isEmpty()) {
            messageService().send(sender, settings().messages().historyEmpty(), Map.of(
                "player",
                name
            ));
            return;
        }

        messageService().send(sender, settings().messages().historyHeader(), Map.of(
            "player",
            name
        ));

        for (PunishmentRecord record : records) {
            messageService().send(sender, settings().messages().historyEntry(), Map.of(
                "type",
                record.type().name().toLowerCase(Locale.ROOT),
                "status",
                record.active() ? "active" : "inactive",
                "reason",
                record.reason(),
                "date",
                messageService().formatInstant(record.createdAt()),
                "player",
                input
            ));
        }
    }
}
