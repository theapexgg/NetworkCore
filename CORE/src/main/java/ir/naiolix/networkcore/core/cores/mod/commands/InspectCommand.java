package ir.naiolix.networkcore.core.cores.mod.commands;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "inspect",
    permission = "networkcore.mod.inspect",
    description = "Inspect a player inventory.",
    senderTypes = {SenderType.PLAYER}
)
public final class InspectCommand extends BaseModCommand {

    public InspectCommand(Supplier<ModSettings> settings, ModMessageService messages) {
        super(settings, messages);
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() <= 1) {
            VisibilityNames.suggestLocal(sender, false)
                .forEach(name -> builder.addSuggest(1, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() != 1) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Player viewer = (Player) sender;
        Player target = target(sender, arguments.getFirst());

        if (target == null) {
            return;
        }

        viewer.openInventory(target.getInventory());
        messages().send(sender, settings().messages().inspected(), Map.of(
            "player", target.getName()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpInspect());
    }
}
