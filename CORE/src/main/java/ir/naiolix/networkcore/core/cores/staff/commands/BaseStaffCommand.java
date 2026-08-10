package ir.naiolix.networkcore.core.cores.staff.commands;

import ir.naiolix.networkcore.configuration.settings.staff.StaffMessages;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

public abstract class BaseStaffCommand extends AbstractCommand {

    private final Supplier<StaffSettings> settings;
    private final StaffCommunicationApiService service;

    protected BaseStaffCommand(
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service
    ) {
        this.settings = settings;
        this.service = service;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        StaffMessages current = this.settings.get().messages();
        String message = switch (failed) {
            case SENDER_NOT_SUPPORTED -> current.invalidArgument();
            case NO_PERMISSION -> current.noPermission();
            case INVALID_ARGUMENT -> current.invalidArgument();
            case PLAYER_NOT_FOUND -> current.invalidArgument();
            case EXCEPTION -> current.error();
        };

        this.service.sendLocal(sender, message);

        if (failed == Failed.INVALID_ARGUMENT) {
            help(sender);
        }
    }

    protected StaffSettings settings() {
        return this.settings.get();
    }

    protected StaffCommunicationApiService service() {
        return this.service;
    }
}
