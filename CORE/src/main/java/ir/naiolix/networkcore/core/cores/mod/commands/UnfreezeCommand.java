package ir.naiolix.networkcore.core.cores.mod.commands;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.service.FreezeService;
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
    name = "unfreeze",
    permission = "networkcore.mod.freeze",
    description = "Unfreeze a player on this server.",
    senderTypes = {SenderType.ALL}
)
public final class UnfreezeCommand extends BaseModCommand {

    private final FreezeService freezeService;

    public UnfreezeCommand(
        Supplier<ModSettings> settings,
        ModMessageService messages,
        FreezeService freezeService
    ) {
        super(settings, messages);
        this.freezeService = freezeService;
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

        Player target = target(sender, arguments.getFirst());

        if (target == null) {
            return;
        }

        this.freezeService.unfreeze(target.getUniqueId());
        messages().send(sender, settings().messages().targetUnfrozen(), Map.of(
            "player", target.getName()
        ));
        messages().send(target, settings().messages().unfrozen());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpFreeze());
    }
}
