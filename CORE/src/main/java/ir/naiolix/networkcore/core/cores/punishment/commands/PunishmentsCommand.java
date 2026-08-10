package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;

import java.util.function.Supplier;

@CommandSpec(
    name = "punishments",
    permission = "networkcore.punishment.history",
    description = "Open a player's punishment history.",
    senderTypes = {SenderType.ALL}
)
public final class PunishmentsCommand extends HistoryCommand {

    public PunishmentsCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentMenuService menus
    ) {
        super(plugin, settings, messages, service, targetResolver, menus);
    }
}
