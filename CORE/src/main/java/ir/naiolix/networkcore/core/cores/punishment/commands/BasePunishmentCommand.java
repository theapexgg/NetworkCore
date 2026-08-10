package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentMessages;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

public abstract class BasePunishmentCommand extends AbstractCommand {

    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;

    protected BasePunishmentCommand(
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages
    ) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        PunishmentMessages current = this.settings.get().messages();
        String message = switch (failed) {
            case SENDER_NOT_SUPPORTED -> current.onlyPlayer();
            case NO_PERMISSION -> current.noPermission();
            case INVALID_ARGUMENT -> current.invalidArgument();
            case PLAYER_NOT_FOUND -> current.playerNotFound();
            case EXCEPTION -> current.error();
        };

        this.messages.send(sender, message);

        if (failed == Failed.INVALID_ARGUMENT) {
            help(sender);
        }
    }

    protected PunishmentSettings settings() {
        return this.settings.get();
    }

    protected PunishmentMessageService messageService() {
        return this.messages;
    }
}
