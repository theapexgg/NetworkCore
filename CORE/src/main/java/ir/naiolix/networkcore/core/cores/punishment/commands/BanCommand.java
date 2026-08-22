package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "ban",
    permission = "networkcore.punishment.ban",
    description = "Ban a player from the network.",
    senderTypes = {SenderType.ALL}
)
public final class BanCommand extends AbstractCreatePunishmentCommand {

    private final NetworkCorePlugin plugin;
    private final CommandTargetResolver targetResolver;
    private final PunishmentMenuService menus;

    public BanCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentMenuService menus
    ) {
        super(
            plugin,
            settings,
            messages,
            service,
            targetResolver,
            PunishmentType.BAN,
            false,
            true,
            false
        );
        this.plugin = plugin;
        this.targetResolver = targetResolver;
        this.menus = menus;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (sender instanceof Player player && arguments.size() == 1) {
            this.targetResolver.resolve(arguments.getFirst(), false)
                .whenComplete((target, throwable) -> this.plugin.getServer().getScheduler().runTask(
                    this.plugin,
                    () -> {
                        if (throwable != null || target.isEmpty()) {
                            messageService().send(player, settings().messages().playerNotFound());
                            return;
                        }

                        this.menus.openBan(player, target.get());
                    }
                ));
            return;
        }

        super.execute(sender, arguments);
    }

    @Override
    protected String helpMessage() {
        return settings().messages().helpBan();
    }
}
