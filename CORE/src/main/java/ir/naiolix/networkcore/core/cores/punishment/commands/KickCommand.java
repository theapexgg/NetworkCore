package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;

import java.util.function.Supplier;

@CommandSpec(
    name = "kick",
    permission = "networkcore.punishment.kick",
    description = "Kick a player from the network.",
    senderTypes = {SenderType.ALL}
)
public final class KickCommand extends AbstractCreatePunishmentCommand {

    public KickCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver
    ) {
        super(
            plugin,
            settings,
            messages,
            service,
            targetResolver,
            PunishmentType.KICK,
            false,
            false,
            false
        );
    }

    @Override
    protected String helpMessage() {
        return settings().messages().helpKick();
    }
}
