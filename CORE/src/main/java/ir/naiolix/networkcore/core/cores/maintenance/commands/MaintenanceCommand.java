package ir.naiolix.networkcore.core.cores.maintenance.commands;

import ir.naiolix.networkcore.core.cores.maintenance.message.MaintenanceMessageService;
import ir.naiolix.networkcore.core.cores.maintenance.service.MaintenanceServiceImpl;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;

@CommandSpec(
    name = "maintenance",
    permission = "networkcore.maintenance.manage",
    description = "Manage network maintenance mode.",
    senderTypes = {SenderType.ALL}
)
public final class MaintenanceCommand extends AbstractCommand {

    private final MaintenanceServiceImpl maintenance;
    private final MaintenanceMessageService messages;

    public MaintenanceCommand(
        MaintenanceServiceImpl maintenance,
        MaintenanceMessageService messages
    ) {
        this.maintenance = maintenance;
        this.messages = messages;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() <= 1) {
            builder.addSuggest(1, "on");
            builder.addSuggest(1, "off");
            builder.addSuggest(1, "bypass");
        }

        if (arguments.size() == 2 && arguments.getFirst().equalsIgnoreCase("bypass")) {
            VisibilityNames.suggestNetwork(
                sender,
                PlayerCore.getInstance().players().onlinePlayers(),
                false
            ).forEach(name -> builder.addSuggest(2, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            help(sender);
            return;
        }

        String action = arguments.getFirst().toLowerCase(java.util.Locale.ROOT);

        if (action.equals("on")) {
            set(sender, true, arguments);
            return;
        }

        if (action.equals("off")) {
            set(sender, false, arguments);
            return;
        }

        if (action.equals("bypass")) {
            bypass(sender, arguments);
            return;
        }

        failed(sender, arguments, Failed.INVALID_ARGUMENT);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        this.messages.send(
            sender,
            "<gray>Use <yellow>/maintenance <on|off></yellow> "
                + "<dark_gray>or</dark_gray> "
                + "<yellow>/maintenance bypass <player></yellow>"
        );
    }

    @Override
    public void help(CommandSender sender) {
        failed(sender, List.of(), Failed.INVALID_ARGUMENT);
    }

    private void set(CommandSender sender, boolean enabled, List<String> arguments) {
        String reason = arguments.size() < 2
            ? "No Reason"
            : String.join(" ", arguments.subList(1, arguments.size()));
        this.maintenance.setEnabled(enabled, sender.getName(), reason);
        this.messages.send(
            sender,
            "<gray>Maintenance mode is now <yellow>{state}</yellow>.",
            Map.of("state", enabled ? "enabled" : "disabled")
        );
    }

    private void bypass(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        this.maintenance.addBypass(VisibilityNames.lookupName(arguments.get(1)), sender.getName());
        this.messages.send(
            sender,
            "<yellow>{player}</yellow> <gray>can bypass maintenance.",
            Map.of("player", arguments.get(1))
        );
    }
}
