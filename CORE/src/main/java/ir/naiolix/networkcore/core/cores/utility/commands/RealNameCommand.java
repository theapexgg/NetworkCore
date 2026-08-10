package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "realname",
    permission = "networkcore.utility.realname",
    description = "Resolve a nickname to a real player name.",
    senderTypes = {SenderType.ALL}
)
public final class RealNameCommand extends BaseUtilityCommand {

    private final PlainTextComponentSerializer serializer;

    public RealNameCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().realName(), messages, targets);
        this.serializer = PlainTextComponentSerializer.plainText();
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String query = String.join(" ", arguments).toLowerCase(Locale.ROOT);
        Optional<Player> found = Bukkit.getOnlinePlayers().stream()
            .filter(player -> this.serializer.serialize(player.displayName())
                .toLowerCase(Locale.ROOT)
                .contains(query))
            .map(Player.class::cast)
            .findFirst();

        if (found.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        messages().send(sender, settings().messages().realName(), Map.of(
            "query",
            String.join(" ", arguments),
            "player",
            found.get().getName()
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpRealName());
    }
}
