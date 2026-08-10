package ir.naiolix.networkcore.core.cores.grant.commands;

import ir.naiolix.networkcore.configuration.settings.grant.GrantMessages;
import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.grant.message.GrantMessageService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

public abstract class BaseGrantCommand extends AbstractCommand {

    private final Supplier<GrantSettings> settings;
    private final GrantMessageService messages;

    protected BaseGrantCommand(Supplier<GrantSettings> settings, GrantMessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        GrantMessages current = this.settings.get().messages();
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

    protected GrantSettings settings() {
        return this.settings.get();
    }

    protected GrantMessageService messageService() {
        return this.messages;
    }
}
