package ir.naiolix.networkcore.core.cores.mod.commands;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

abstract class BaseModCommand extends AbstractCommand {

    private final Supplier<ModSettings> settings;
    private final ModMessageService messages;

    protected BaseModCommand(Supplier<ModSettings> settings, ModMessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        switch (failed) {
            case SENDER_NOT_SUPPORTED -> this.messages.send(
                sender,
                this.settings.get().messages().onlyPlayer()
            );
            case NO_PERMISSION -> this.messages.send(
                sender,
                this.settings.get().messages().noPermission()
            );
            default -> this.messages.send(sender, this.settings.get().messages().invalidArgument());
        }
    }

    protected Player target(CommandSender sender, String name) {
        Player target = VisibilityNames.localPlayer(name).orElse(null);

        if (target == null) {
            this.messages.send(sender, this.settings.get().messages().playerNotFound());
        }

        return target;
    }

    protected ModSettings settings() {
        return this.settings.get();
    }

    protected ModMessageService messages() {
        return this.messages;
    }
}
