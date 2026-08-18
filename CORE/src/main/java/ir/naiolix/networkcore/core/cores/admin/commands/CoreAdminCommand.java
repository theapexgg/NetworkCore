package ir.naiolix.networkcore.core.cores.admin.commands;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

import java.util.List;

@CommandSpec(
    name = "core",
    permission = "networkcore.core.reload",
    description = "Reload safe NetworkCore configuration.",
    senderTypes = {SenderType.ALL}
)
public final class CoreAdminCommand extends AbstractCommand {

    private final NetworkCorePlugin plugin;
    private final MiniMessage miniMessage;

    public CoreAdminCommand(NetworkCorePlugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() <= 1) {
            builder.addSuggest(1, "reload");
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.size() != 1 || !arguments.getFirst().equalsIgnoreCase("reload")) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        this.plugin.reload();
        LegacyText.send(sender, this.miniMessage.deserialize(
            "<gold><bold>NetworkCore</bold></gold> "
                + "<gray>›</gray> <gray>Safe configuration reloaded.</gray>"
        ));
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        help(sender);
    }

    @Override
    public void help(CommandSender sender) {
        LegacyText.send(sender, this.miniMessage.deserialize(
            "<gray>Use <yellow>/core reload</yellow>.</gray>"
        ));
    }
}
