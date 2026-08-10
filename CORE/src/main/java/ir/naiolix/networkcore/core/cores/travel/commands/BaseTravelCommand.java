package ir.naiolix.networkcore.core.cores.travel.commands;

import ir.naiolix.networkcore.configuration.settings.travel.TravelCommandState;
import ir.naiolix.networkcore.configuration.settings.travel.TravelMessages;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class BaseTravelCommand extends AbstractCommand {

    private final Supplier<TravelSettings> settings;
    private final Function<TravelSettings, TravelCommandState> commandState;
    private final TravelMessageService messages;
    private final TravelService travel;

    protected BaseTravelCommand(
        Supplier<TravelSettings> settings,
        Function<TravelSettings, TravelCommandState> commandState,
        TravelMessageService messages,
        TravelService travel
    ) {
        this.settings = settings;
        this.commandState = commandState;
        this.messages = messages;
        this.travel = travel;
    }

    @Override
    public final void execute(CommandSender sender, List<String> arguments) {
        if (!state().enabled()) {
            this.messages.send(sender, settings().messages().commandDisabled());
            return;
        }

        executeTravel(sender, arguments);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        TravelMessages current = settings().messages();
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

    protected abstract void executeTravel(CommandSender sender, List<String> arguments);

    protected TravelSettings settings() {
        return this.settings.get();
    }

    protected TravelMessageService messages() {
        return this.messages;
    }

    protected TravelService travel() {
        return this.travel;
    }

    protected TravelCommandState state() {
        return this.commandState.apply(settings());
    }

    protected Map<String, String> pair(String key, String value) {
        return Map.of(key, value);
    }
}
