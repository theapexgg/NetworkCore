package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityState;
import ir.naiolix.networkcore.core.cores.utility.visibility.menu.VisibilityMenuService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "vanish",
    aliases = {"v"},
    permission = "networkcore.vanish.use",
    description = "Toggle vanish mode.",
    senderTypes = {SenderType.PLAYER}
)
public final class VanishCommand extends BaseUtilityCommand {

    private final VisibilityService visibility;
    private final VisibilityMenuService menus;

    public VanishCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        VisibilityService visibility,
        VisibilityMenuService menus
    ) {
        super(settings, value -> value.commands().vanish(), messages, targets);
        this.visibility = visibility;
        this.menus = menus;
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;

        if (!arguments.isEmpty()) {
            runSubcommand(player, arguments);
            return;
        }

        boolean vanished = this.visibility.toggleVanish(player);
        String message = vanished
            ? settings().messages().vanishEnabled()
            : settings().messages().vanishDisabled();
        messages().send(sender, message, Map.of("player", player.getName()));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "panel")
            .addSuggest(1, "list")
            .addSuggest(1, "help")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpVanish());
    }

    private void runSubcommand(Player player, List<String> arguments) {
        String sub = arguments.get(0).toLowerCase(java.util.Locale.ROOT);

        switch (sub) {
            case "panel" -> this.menus.openVanish(player);
            case "list" -> sendList(player);
            case "help" -> help(player);
            default -> failed(player, arguments, Failed.INVALID_ARGUMENT);
        }
    }

    private void sendList(Player player) {
        List<VisibilityState> vanished = this.visibility.states()
            .stream()
            .filter(VisibilityState::vanished)
            .filter(state -> this.visibility.isNetworkOnline(state.playerId()))
            .sorted(Comparator.comparing(VisibilityState::visibleName,
                String.CASE_INSENSITIVE_ORDER))
            .toList();

        if (vanished.isEmpty()) {
            messages().send(player, "<gray>No vanished players are online.");
            return;
        }

        String names = vanished.stream()
            .map(state -> "<yellow>" + safe(state.visibleName()) + "</yellow>")
            .collect(java.util.stream.Collectors.joining("<dark_gray>, </dark_gray>"));
        messages().send(player, "<gold>Vanished</gold> <dark_gray>›</dark_gray> <gray>"
            + names + "</gray>");
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
