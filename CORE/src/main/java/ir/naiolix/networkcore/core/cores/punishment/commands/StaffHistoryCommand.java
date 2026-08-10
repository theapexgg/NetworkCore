package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "staffhistory",
    permission = "networkcore.punishment.staffhistory",
    description = "Open staff punishment action history.",
    senderTypes = {SenderType.PLAYER}
)
public final class StaffHistoryCommand extends BasePunishmentCommand {

    private final NetworkCorePlugin plugin;
    private final CommandTargetResolver targetResolver;
    private final PunishmentMenuService menus;

    public StaffHistoryCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        CommandTargetResolver targetResolver,
        PunishmentMenuService menus
    ) {
        super(settings, messages);
        this.plugin = plugin;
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

        Player player = (Player) sender;
        this.targetResolver.resolve(arguments.getFirst(), false)
            .whenComplete((target, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> {
                    if (throwable != null || target.isEmpty()) {
                        messageService().send(player, settings().messages().playerNotFound());
                        return;
                    }

                    this.menus.openStaffHistory(player, target.get());
                    messageService().send(player, settings().messages().guiOpened(), Map.of(
                        "menu",
                        "staff history",
                        "player",
                        target.get().name()
                    ));
                }
            ));
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpStaffHistory());
    }
}
