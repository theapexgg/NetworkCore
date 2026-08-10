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
    name = "tempmute",
    permission = "networkcore.punishment.tempmute",
    description = "Temporarily mute a player globally.",
    senderTypes = {SenderType.ALL}
)
public final class TempMuteCommand extends AbstractCreatePunishmentCommand {

    public TempMuteCommand(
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
            PunishmentType.MUTE,
            true,
            true,
            false
        );
    }

    @Override
    protected String helpMessage() {
        return settings().messages().helpTempMute();
    }
}
