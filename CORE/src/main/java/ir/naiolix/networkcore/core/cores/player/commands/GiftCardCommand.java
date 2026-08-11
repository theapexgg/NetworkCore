package ir.naiolix.networkcore.core.cores.player.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkTebexGiftCard;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerTebexSettings;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.service.TebexGiftCardService;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Network-wide store credit: /giftcard · /giftcards · /credit · /storecredit
 */
@CommandSpec(
    name = "giftcard",
    permission = "",
    description = "View or manage network store-credit gift cards.",
    senderTypes = {SenderType.ALL}
)
public final class GiftCardCommand extends BasePlayerCommand {

    private final NetworkCorePlugin plugin;
    private final PlayerNetworkService players;
    private final TebexGiftCardService tebex;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public GiftCardCommand(
        NetworkCorePlugin plugin,
        Supplier<PlayerSettings> settings,
        PlayerMessageService messages,
        PlayerNetworkService players,
        TebexGiftCardService tebex
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.players = players;
        this.tebex = tebex;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        if (!isAdmin(sender)) {
            return builder.build();
        }
        if (arguments.isEmpty() || arguments.size() == 1) {
            builder.addSuggest(1, "create");
            builder.addSuggest(1, "giveitem");
            builder.addSuggest(1, "void");
            builder.addSuggest(1, "view");
            builder.addSuggest(1, "help");
        }
        if (arguments.size() == 2) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                builder.addSuggest(2, online.getName());
            }
        }
        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (!this.tebex.enabled()) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Store credit is disabled.</red>"
            ));
            return;
        }

        if (!arguments.isEmpty() && isAdmin(sender)) {
            String sub = arguments.getFirst().toLowerCase(Locale.ROOT);
            if (sub.equals("create") || sub.equals("give") || sub.equals("issue")) {
                handleCreate(sender, arguments);
                return;
            }
            if (sub.equals("giveitem") || sub.equals("item")) {
                handleGiveItem(sender, arguments);
                return;
            }
            if (sub.equals("void") || sub.equals("delete")) {
                handleVoid(sender, arguments);
                return;
            }
            if (sub.equals("view") || sub.equals("check")) {
                handleViewOther(sender, arguments);
                return;
            }
            if (sub.equals("help")) {
                help(sender);
                return;
            }
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Players only, or use admin sub-commands.</red>"
            ));
            help(sender);
            return;
        }

        this.players.findWallet(player.getUniqueId()).whenComplete((wallet, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || wallet == null) {
                    messageService().send(sender, settings().messages().error());
                    return;
                }
                this.tebex.sendPlayerCards(player, wallet.tebexGiftCards(), true);
                for (NetworkTebexGiftCard card : wallet.tebexGiftCards()) {
                    if (!card.voided()) {
                        this.tebex.refreshRemainingAsync(player.getUniqueId(), card, null);
                    }
                }
            })
        );
    }

    @Override
    public void help(CommandSender sender) {
        sender.sendMessage(this.miniMessage.deserialize(
            "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> "
                + "<gray>Use </gray><white>/giftcard</white><gray> to view your codes.</gray>"
        ));
        if (isAdmin(sender)) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<yellow>/giftcard create <player> <amount> [note]</yellow>"
            ));
            sender.sendMessage(this.miniMessage.deserialize(
                "<yellow>/giftcard giveitem <player> <index|code></yellow>"
            ));
            sender.sendMessage(this.miniMessage.deserialize(
                "<yellow>/giftcard void <player> <index|id|code></yellow>"
            ));
            sender.sendMessage(this.miniMessage.deserialize(
                "<yellow>/giftcard view <player></yellow>"
            ));
        }
    }

    private void handleCreate(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 3) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Usage: /giftcard create <player> <amount> [note...]</red>"
            ));
            return;
        }
        ResolvedTarget target = resolveTarget(arguments.get(1));
        if (target == null) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(arguments.get(2));
        } catch (NumberFormatException exception) {
            sender.sendMessage(this.miniMessage.deserialize("<red>Invalid amount.</red>"));
            return;
        }

        StringBuilder note = new StringBuilder();
        for (int index = 3; index < arguments.size(); index++) {
            if (!note.isEmpty()) {
                note.append(' ');
            }
            note.append(arguments.get(index));
        }

        sender.sendMessage(this.miniMessage.deserialize(
            "<gray>Creating Tebex gift card for </gray><white>" + target.name() + "</white><gray>...</gray>"
        ));
        this.tebex.createAsync(target.uniqueId(), target.name(), amount, note.toString(), sender.getName())
            .whenComplete((card, throwable) ->
                this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                    if (throwable != null || card == null) {
                        String message = throwable == null
                            ? "Unknown error."
                            : throwable.getMessage();
                        sender.sendMessage(this.miniMessage.deserialize(
                            "<red>" + (message == null ? "Tebex API error." : message) + "</red>"
                        ));
                        return;
                    }
                    sender.sendMessage(this.miniMessage.deserialize(
                        "<green>Created </green><gold>$"
                            + TebexGiftCardService.formatAmount(card.amount())
                            + "</gold><green> store credit for </green><white>"
                            + target.name()
                            + "</white> <dark_gray>(</dark_gray><gray>code </gray><white>"
                            + card.code()
                            + "</white><dark_gray>)</dark_gray>"
                    ));
                })
            );
    }

    private void handleGiveItem(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 3) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Usage: /giftcard giveitem <player> <index|code></red>"
            ));
            return;
        }
        Player target = Bukkit.getPlayerExact(arguments.get(1));
        if (target == null) {
            sender.sendMessage(this.miniMessage.deserialize("<red>Player must be online.</red>"));
            return;
        }
        this.players.findWallet(target.getUniqueId()).whenComplete((wallet, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || wallet == null) {
                    messageService().send(sender, settings().messages().error());
                    return;
                }
                NetworkTebexGiftCard card = this.tebex.findCard(wallet, arguments.get(2));
                if (card == null) {
                    sender.sendMessage(this.miniMessage.deserialize("<red>Gift card not found.</red>"));
                    return;
                }
                this.tebex.givePaperItem(target, card);
                sender.sendMessage(this.miniMessage.deserialize(
                    "<green>Gave store-credit paper to </green><white>" + target.getName() + "</white>"
                ));
                target.sendMessage(this.miniMessage.deserialize(
                    "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> "
                        + "<gray>Paper item re-issued. Also see </gray><white>/giftcard</white>"
                ));
            })
        );
    }

    private void handleVoid(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 3) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Usage: /giftcard void <player> <index|id|code></red>"
            ));
            return;
        }
        ResolvedTarget target = resolveTarget(arguments.get(1));
        if (target == null) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }
        this.players.findWallet(target.uniqueId()).whenComplete((wallet, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || wallet == null) {
                    messageService().send(sender, settings().messages().error());
                    return;
                }
                NetworkTebexGiftCard card = this.tebex.findCard(wallet, arguments.get(2));
                if (card == null) {
                    sender.sendMessage(this.miniMessage.deserialize("<red>Gift card not found.</red>"));
                    return;
                }
                if (card.voided()) {
                    sender.sendMessage(this.miniMessage.deserialize(
                        "<red>That card is already voided.</red>"
                    ));
                    return;
                }
                sender.sendMessage(this.miniMessage.deserialize(
                    "<gray>Voiding gift card </gray><white>" + card.code() + "</white><gray>...</gray>"
                ));
                this.tebex.voidAsync(target.uniqueId(), card).whenComplete((voided, voidError) ->
                    this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                        if (voidError != null || voided == null) {
                            String message = voidError == null
                                ? "Unknown error."
                                : voidError.getMessage();
                            sender.sendMessage(this.miniMessage.deserialize(
                                "<red>" + (message == null ? "Tebex API error." : message) + "</red>"
                            ));
                            return;
                        }
                        sender.sendMessage(this.miniMessage.deserialize(
                            "<green>Voided gift card </green><white>" + voided.code() + "</white>"
                        ));
                    })
                );
            })
        );
    }

    private void handleViewOther(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            sender.sendMessage(this.miniMessage.deserialize(
                "<red>Usage: /giftcard view <player></red>"
            ));
            return;
        }
        ResolvedTarget target = resolveTarget(arguments.get(1));
        if (target == null) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }
        this.players.findWallet(target.uniqueId()).whenComplete((wallet, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || wallet == null) {
                    messageService().send(sender, settings().messages().error());
                    return;
                }
                if (!(sender instanceof Player viewer)) {
                    sender.sendMessage(this.miniMessage.deserialize(
                        "<gold>Store credit for </gold><white>" + target.name() + "</white><gold>:</gold>"
                    ));
                    int index = 1;
                    for (NetworkTebexGiftCard card : wallet.tebexGiftCards()) {
                        sender.sendMessage(this.miniMessage.deserialize(
                            "<yellow>#" + index + "</yellow> <white>$"
                                + TebexGiftCardService.formatAmount(card.amount())
                                + "</white> <gray>code=</gray><white>"
                                + card.code()
                                + "</white>"
                                + (card.voided() ? " <red>VOID</red>" : "")
                        ));
                        index++;
                    }
                    return;
                }
                sender.sendMessage(this.miniMessage.deserialize(
                    "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> "
                        + "<gray>Viewing </gray><white>" + target.name() + "</white>"
                ));
                this.tebex.sendPlayerCards(viewer, wallet.tebexGiftCards(), true);
            })
        );
    }

    private boolean isAdmin(CommandSender sender) {
        PlayerTebexSettings tebex = settings().tebex();
        String permission = tebex.giftcardAdminPermission();
        return permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    private ResolvedTarget resolveTarget(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact(input);
        if (online != null) {
            return new ResolvedTarget(online.getUniqueId(), online.getName());
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(input);
        if (offline.getUniqueId() == null) {
            return null;
        }
        String name = offline.getName() != null ? offline.getName() : input;
        if (!offline.hasPlayedBefore() && !offline.isOnline() && offline.getName() == null) {
            // Still allow name-based UUID for admin create of never-seen players.
            return new ResolvedTarget(offline.getUniqueId(), name);
        }
        return new ResolvedTarget(offline.getUniqueId(), name);
    }

    private record ResolvedTarget(UUID uniqueId, String name) {
    }
}
