package ir.naiolix.networkcore.core.cores.mod.commands;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.service.StaffModeService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

@CommandSpec(
    name = "mod",
    permission = "networkcore.mod.use",
    description = "Toggle staff mode.",
    senderTypes = {SenderType.PLAYER}
)
public final class ModCommand extends BaseModCommand {

    private final StaffModeService staffMode;

    public ModCommand(
        Supplier<ModSettings> settings,
        ModMessageService messages,
        StaffModeService staffMode
    ) {
        super(settings, messages);
        this.staffMode = staffMode;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (!arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        this.staffMode.toggle((Player) sender);
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpMod());
    }
}
