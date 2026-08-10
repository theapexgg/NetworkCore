package ir.naiolix.networkcore.core.cores.messaging.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.service.PrivateMessageService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "ignorelist",
    permission = "",
    description = "View ignored players.",
    senderTypes = {SenderType.PLAYER}
)
public final class IgnoreListCommand extends BaseMessagingCommand {

    private final NetworkCorePlugin plugin;
    private final PrivateMessageService service;

    public IgnoreListCommand(
        NetworkCorePlugin plugin,
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages,
        PrivateMessageService service
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;

        this.service.ignoredNames(player.getUniqueId())
            .whenComplete((ignored, throwable) -> this.plugin.getServer().getScheduler().runTask(
                this.plugin,
                () -> sendList(sender, ignored, throwable)
            ));
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, settings().messages().helpIgnoreList());
    }

    private void sendList(CommandSender sender, List<String> ignored, Throwable throwable) {
        if (throwable != null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (ignored == null || ignored.isEmpty()) {
            messageService().send(sender, settings().messages().ignoreEmpty());
            return;
        }

        messageService().send(
            sender,
            settings().messages().ignoreListHeader(),
            Map.of("players", String.join(", ", ignored))
        );
    }
}
