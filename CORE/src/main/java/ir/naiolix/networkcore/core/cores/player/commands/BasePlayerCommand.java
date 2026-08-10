package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.configuration.settings.player.PlayerMessages;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public abstract class BasePlayerCommand extends AbstractCommand {

    private final Supplier<PlayerSettings> settings;
    private final PlayerMessageService messages;

    protected BasePlayerCommand(
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages
    ) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        PlayerMessages current = this.settings.get().messages();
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

    protected PlayerSettings settings() {
        return this.settings.get();
    }

    protected PlayerMessageService messageService() {
        return this.messages;
    }

    protected Map<String, String> pair(String key, String value) {
        return Map.of(key, value);
    }
}
