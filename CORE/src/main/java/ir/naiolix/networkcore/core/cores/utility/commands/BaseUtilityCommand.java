package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandState;
import ir.naiolix.networkcore.configuration.settings.utility.UtilityMessages;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class BaseUtilityCommand extends AbstractCommand {

    private final Supplier<UtilitySettings> settings;
    private final Function<UtilitySettings, UtilityCommandState> commandState;
    private final UtilityMessageService messages;
    private final UtilityTargetResolver targets;

    protected BaseUtilityCommand(
        Supplier<UtilitySettings> settings,
        Function<UtilitySettings, UtilityCommandState> commandState,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        this.settings = settings;
        this.commandState = commandState;
        this.messages = messages;
        this.targets = targets;
    }

    @Override
    public final void execute(CommandSender sender, List<String> arguments) {
        if (!state().enabled()) {
            this.messages.send(sender, settings().messages().commandDisabled());
            return;
        }

        executeUtility(sender, arguments);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        UtilityMessages current = settings().messages();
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

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggests(Math.max(1, arguments.size()), this.targets.onlineNames(sender))
            .build();
    }

    protected abstract void executeUtility(CommandSender sender, List<String> arguments);

    protected UtilitySettings settings() {
        return this.settings.get();
    }

    protected UtilityMessageService messages() {
        return this.messages;
    }

    protected UtilityTargetResolver targets() {
        return this.targets;
    }

    protected UtilityCommandState state() {
        return this.commandState.apply(settings());
    }

    protected Map<String, String> pair(String key, String value) {
        return Map.of(key, value);
    }
}
