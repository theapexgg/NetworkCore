package ir.naiolix.networkcore.libraries.command;

import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

public abstract class AbstractCommand {

    private final CommandMetadata metadata;

    protected AbstractCommand() {
        CommandSpec spec = getClass().getAnnotation(CommandSpec.class);

        if (spec == null) {
            throw new IllegalStateException("Command class is missing @CommandSpec.");
        }

        this.metadata = new CommandMetadata(
            spec.name(),
            List.copyOf(Arrays.asList(spec.aliases())),
            spec.permission(),
            spec.description(),
            Set.copyOf(Arrays.asList(spec.senderTypes()))
        );
    }

    public final CommandMetadata metadata() {
        return this.metadata;
    }

    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return Suggests.empty();
    }

    public abstract void execute(CommandSender sender, List<String> arguments);

    public abstract void failed(CommandSender sender, List<String> arguments, Failed failed);

    public abstract void help(CommandSender sender);
}
