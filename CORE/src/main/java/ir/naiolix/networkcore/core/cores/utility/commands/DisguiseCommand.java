package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityState;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankMeta;
import ir.naiolix.networkcore.core.cores.utility.visibility.menu.VisibilityMenuService;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "disguise",
    aliases = {"undisguise"},
    permission = "networkcore.disguise.use",
    description = "Manage LuckPerms-aware disguises.",
    senderTypes = {SenderType.PLAYER}
)
public final class DisguiseCommand extends BaseUtilityCommand {

    private final VisibilityService visibility;
    private final VisibilityMenuService menus;

    public DisguiseCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets,
        VisibilityService visibility,
        VisibilityMenuService menus
    ) {
        super(settings, value -> value.commands().disguise(), messages, targets);
        this.visibility = visibility;
        this.menus = menus;
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;

        if (arguments.isEmpty()) {
            this.menus.openDisguise(player);
            return;
        }

        String sub = arguments.get(0).toLowerCase(Locale.ROOT);

        switch (sub) {
            case "panel" -> this.menus.openDisguise(player);
            case "list" -> sendList(player);
            case "help" -> help(player);
            case "off", "reset", "clear" -> reset(player, player);
            case "rank" -> setOwnRank(player, arguments);
            case "player", "user", "target" -> disguiseTarget(player, arguments);
            default -> disguiseSelf(player, arguments);
        }
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder()
            .addSuggest(1, "panel")
            .addSuggest(1, "list")
            .addSuggest(1, "off")
            .addSuggest(1, "reset")
            .addSuggest(1, "rank")
            .addSuggest(1, "player")
            .addSuggest(1, "help");

        if (arguments.size() == 2 && arguments.get(0).equalsIgnoreCase("rank")) {
            for (DisguiseRankMeta rank : this.visibility.ranks().ranks(null)) {
                builder.addSuggest(2, rank.name());
            }
        }

        if (arguments.size() == 2 && arguments.get(0).equalsIgnoreCase("player")) {
            for (String target : VisibilityNames.suggestLocal(sender, false)) {
                builder.addSuggest(2, target);
            }
        }

        if (arguments.size() == 4 && arguments.get(0).equalsIgnoreCase("player")) {
            for (DisguiseRankMeta rank : this.visibility.ranks().ranks(null)) {
                builder.addSuggest(4, rank.name());
            }
        }

        if (arguments.size() == 2 && !reserved(arguments.get(0))) {
            for (DisguiseRankMeta rank : this.visibility.ranks().ranks(null)) {
                builder.addSuggest(2, rank.name());
            }
        }

        return builder.build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpDisguise());
    }

    private void disguiseSelf(Player player, List<String> arguments) {
        String name = arguments.get(0);
        String rank = arguments.size() >= 2 ? arguments.get(1) : this.visibility.ranks()
            .bestGroup(player.getUniqueId());
        this.visibility.disguise(player, name, rank);
        messages().send(player, settings().messages().disguiseSet(), Map.of(
            "name", name,
            "rank", rank
        ));
    }

    private void setOwnRank(Player player, List<String> arguments) {
        if (arguments.size() < 2) {
            messages().send(player, "<gray>Use <yellow>/disguise rank <rank></yellow><gray>.");
            return;
        }

        this.visibility.disguiseRank(player, arguments.get(1));
        messages().send(player, "<gray>Your disguise rank is now <yellow>{rank}</yellow><gray>.",
            Map.of("rank", arguments.get(1)));
    }

    private void disguiseTarget(Player sender, List<String> arguments) {
        if (arguments.size() < 3) {
            messages().send(sender, "<gray>Use <yellow>/disguise player <player> <name> "
                + "[rank]</yellow><gray>.");
            return;
        }

        Player target = VisibilityNames.localPlayer(arguments.get(1)).orElse(null);

        if (target == null) {
            messages().send(sender, settings().messages().playerNotFound());
            return;
        }

        String rank = arguments.size() >= 4 ? arguments.get(3) : this.visibility.ranks()
            .bestGroup(target.getUniqueId());
        this.visibility.disguise(target, arguments.get(2), rank);
        messages().send(sender, "<gray>Disguised <yellow>{player}</yellow> as "
            + "<yellow>{name}</yellow> <dark_gray>|</dark_gray> <gray>{rank}</gray>.", Map.of(
            "player", target.getName(),
            "name", arguments.get(2),
            "rank", rank
        ));
    }

    private void reset(Player sender, Player target) {
        this.visibility.undisguise(target);
        messages().send(sender, settings().messages().disguiseReset(), Map.of(
            "player",
            target.getName()
        ));
    }

    private void sendList(Player player) {
        List<VisibilityState> disguised = this.visibility.states().stream()
            .filter(VisibilityState::disguised)
            .sorted(Comparator.comparing(VisibilityState::visibleName,
                String.CASE_INSENSITIVE_ORDER))
            .toList();

        if (disguised.isEmpty()) {
            messages().send(player, "<gray>No disguised players are online.");
            return;
        }

        messages().send(player, "<gold>Disguised players</gold>");

        for (VisibilityState state : disguised) {
            messages().send(player, "<dark_gray>›</dark_gray> <yellow>"
                + safe(state.visibleName()) + "</yellow> <dark_gray>|</dark_gray> <gray>rank "
                + "<white>" + safe(state.rank()) + "</white> <dark_gray>|</dark_gray> real "
                + "<white>" + safe(state.playerName()) + "</white></gray>");
        }
    }

    private boolean reserved(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "panel", "list", "off", "reset", "clear", "rank", "player", "user", "target",
                 "help" -> true;
            default -> false;
        };
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }
}
