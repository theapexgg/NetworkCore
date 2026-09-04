package ir.naiolix.networkcore.core.cores.friends.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.friends.FriendOperationResult;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.friends.message.FriendMessageService;
import ir.naiolix.networkcore.core.cores.friends.model.FriendRecord;
import ir.naiolix.networkcore.core.cores.friends.service.FriendNotificationService;
import ir.naiolix.networkcore.core.cores.friends.service.FriendService;
import ir.naiolix.networkcore.core.cores.friends.service.FriendsServiceImpl;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.CommandSenderView;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@CommandSpec(
    name = "friends",
    aliases = {"friend", "f"},
    permission = "",
    description = "Manage network friends.",
    senderTypes = {SenderType.PLAYER}
)
public final class FriendsCommand extends AbstractCommand {

    private final NetworkCorePlugin plugin;
    private final FriendService lookup;
    private final FriendsServiceImpl friends;
    private final FriendMessageService messages;
    private final FriendNotificationService notifications;

    public FriendsCommand(
        NetworkCorePlugin plugin,
        FriendService lookup,
        FriendsServiceImpl friends,
        FriendMessageService messages,
        FriendNotificationService notifications
    ) {
        this.plugin = plugin;
        this.lookup = lookup;
        this.friends = friends;
        this.messages = messages;
        this.notifications = notifications;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder()
            .addSuggest(1, "add")
            .addSuggest(1, "accept")
            .addSuggest(1, "deny")
            .addSuggest(1, "remove")
            .addSuggest(1, "delete")
            .addSuggest(1, "list")
            .addSuggest(1, "online")
            .addSuggest(1, "requests")
            .addSuggest(1, "help");

        if (arguments.size() >= 2) {
            VisibilityNames.suggestNetwork(
                sender,
                this.lookup.onlinePlayers(),
                false
            ).forEach(name -> builder.addSuggest(2, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;

        if (arguments.isEmpty()) {
            sendHelp(sender);
            return;
        }

        String sub = arguments.get(0).toLowerCase(java.util.Locale.ROOT);

        switch (sub) {
            case "add" -> requireTarget(player, arguments, this::add);
            case "accept" -> requireTarget(player, arguments, this::accept);
            case "deny" -> requireTarget(player, arguments, this::deny);
            case "remove", "delete", "del" -> requireTarget(player, arguments, this::remove);
            case "list" -> list(player, false);
            case "online" -> list(player, true);
            case "requests" -> requests(player);
            case "help" -> sendHelp(sender);
            default -> sendHelp(sender);
        }
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        switch (failed) {
            case SENDER_NOT_SUPPORTED -> this.messages.send(
                sender,
                "<red>This command is only available in-game."
            );
            case NO_PERMISSION -> this.messages.send(
                sender,
                "<red>You do not have access to that command."
            );
            case PLAYER_NOT_FOUND -> this.messages.send(
                sender,
                "<red>That player could not be found."
            );
            case INVALID_ARGUMENT -> sendHelp(sender);
            case EXCEPTION -> this.messages.send(
                sender,
                "<red>Could not update friends."
            );
        }
    }

    @Override
    public void help(CommandSender sender) {
        sendHelp(sender);
    }

    private void requireTarget(
        Player viewer,
        List<String> arguments,
        TargetAction action
    ) {
        if (arguments.size() < 2) {
            sendUsage(viewer, arguments.isEmpty() ? "add" : arguments.get(0));
            return;
        }

        String targetName = VisibilityNames.lookupName(arguments.get(1));
        this.lookup.resolve(targetName).whenComplete((target, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null || target.isEmpty()) {
                    failed(viewer, arguments, Failed.PLAYER_NOT_FOUND);
                    return;
                }

                FriendService.PlayerIdentity identity = target.get();
                UtilityCore core = UtilityCore.current();
                if (core != null && core.visibility() != null
                    && !core.visibility().canSee(new CommandSenderView(viewer), identity.uniqueId())) {
                    failed(viewer, arguments, Failed.PLAYER_NOT_FOUND);
                    return;
                }

                action.run(viewer, identity);
            })
        );
    }

    private void add(Player player, FriendService.PlayerIdentity target) {
        this.friends.request(
            player.getUniqueId(),
            player.getName(),
            target.uniqueId(),
            target.name()
        ).whenComplete((result, throwable) -> {
            if (throwable == null && result == FriendOperationResult.SENT) {
                this.notifications.publishRequest(
                    player.getUniqueId(),
                    player.getName(),
                    target.uniqueId()
                );
            }

            runResult(player, result, throwable, target.name());
        });
    }

    private void accept(Player player, FriendService.PlayerIdentity target) {
        this.friends.accept(
            player.getUniqueId(),
            player.getName(),
            target.uniqueId(),
            target.name()
        ).whenComplete((result, throwable) -> runResult(
            player,
            result,
            throwable,
            target.name()
        ));
    }

    private void deny(Player player, FriendService.PlayerIdentity target) {
        this.friends.deny(
            player.getUniqueId(),
            player.getName(),
            target.uniqueId(),
            target.name()
        ).whenComplete((result, throwable) -> runResult(
            player,
            result,
            throwable,
            target.name()
        ));
    }

    private void remove(Player player, FriendService.PlayerIdentity target) {
        this.friends.remove(
            player.getUniqueId(),
            player.getName(),
            target.uniqueId(),
            target.name()
        ).whenComplete((result, throwable) -> runResult(
            player,
            result,
            throwable,
            target.name()
        ));
    }

    private void list(Player player, boolean onlineOnly) {
        this.lookup.friends(player.getUniqueId()).whenComplete((friends, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null) {
                    failed(player, List.of(), Failed.EXCEPTION);
                    return;
                }

                Set<UUID> online = onlineIds(player);
                List<String> names = friends.stream()
                    .filter(friend -> !onlineOnly
                        || online.contains(friend.otherId(player.getUniqueId())))
                    .map(friend -> formatFriend(player, friend, online))
                    .toList();

                if (names.isEmpty()) {
                    this.messages.send(player, onlineOnly
                        ? "<gray>No friends are online."
                        : "<gray>Your friend list is empty.");
                    return;
                }

                this.messages.send(
                    player,
                    "<white>{friends}",
                    Map.of("friends", String.join("<dark_gray>, </dark_gray>", names))
                );
            })
        );
    }

    private void requests(Player player) {
        this.lookup.pending(player.getUniqueId()).whenComplete((pending, throwable) ->
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (throwable != null) {
                    failed(player, List.of(), Failed.EXCEPTION);
                    return;
                }

                if (pending.isEmpty()) {
                    this.messages.send(player, "<gray>You have no pending friend requests.");
                    return;
                }

                List<String> names = pending.stream()
                    .map(record -> this.messages.userText(VisibilityNames.visibleName(
                        record.otherId(player.getUniqueId()),
                        record.otherName(player.getUniqueId())
                    )))
                    .toList();
                this.messages.send(
                    player,
                    "<gray>Pending requests:</gray> <white>{players}",
                    Map.of("players", String.join("<dark_gray>, </dark_gray><white>", names))
                );
            })
        );
    }

    private Set<UUID> onlineIds(Player viewer) {
        Set<UUID> ids = new HashSet<>();
        UtilityCore core = UtilityCore.current();

        for (NetworkPlayerSnapshot snapshot : this.lookup.onlinePlayers()) {
            boolean visible = core == null || core.visibility() == null
                || core.visibility().canSee(new CommandSenderView(viewer), snapshot.uniqueId());

            if (visible) {
                ids.add(snapshot.uniqueId());
            }
        }

        return ids;
    }

    private String formatFriend(Player viewer, FriendRecord friend, Set<UUID> online) {
        UUID friendId = friend.otherId(viewer.getUniqueId());
        String status = online.contains(friendId)
            ? "<green>online</green>"
            : "<red>offline</red>";
        return "<white>" + this.messages.userText(VisibilityNames.visibleName(
            friendId,
            friend.otherName(viewer.getUniqueId())
        )) + "</white> <dark_gray>[</dark_gray>" + status + "<dark_gray>]</dark_gray>";
    }

    private void runResult(
        Player player,
        FriendOperationResult result,
        Throwable throwable,
        String targetName
    ) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            if (throwable != null) {
                failed(player, List.of(), Failed.EXCEPTION);
                return;
            }

            this.messages.send(
                player,
                message(result),
                Map.of("player", this.messages.userText(targetName))
            );
        });
    }

    private String message(FriendOperationResult result) {
        return switch (result) {
            case SENT -> "<gray>Friend request sent to <white>{player}</white><gray>.";
            case ACCEPTED -> "<gray>You are now friends with <white>{player}</white><gray>.";
            case DENIED -> "<gray>Denied friend request from <white>{player}</white><gray>.";
            case REMOVED -> "<gray>Removed <white>{player}</white><gray> from friends.";
            case ALREADY_FRIENDS -> "<white>{player}</white><gray> is already your friend.";
            case ALREADY_REQUESTED -> "<gray>You already sent "
                + "<white>{player}</white><gray> a request.";
            case NO_REQUEST -> "<red>No pending request from that player.";
            case NOT_FRIENDS -> "<red>That player is not in your friends list.";
            case SELF -> "<red>You cannot add yourself.";
            case FAILED -> "<red>Could not update friends.";
        };
    }

    private void sendHelp(CommandSender sender) {
        this.messages.sendBlank(sender);
        this.messages.send(sender, "<gray>Help Menu");
        this.messages.sendBlank(sender);
        this.messages.sendHelpLine(
            sender, "add", "/friends add <player>", "/friends add ", "Send a friend request.", false
        );
        this.messages.sendHelpLine(
            sender, "accept", "/friends accept <player>", "/friends accept ",
            "Accept a pending request.", false
        );
        this.messages.sendHelpLine(
            sender, "deny", "/friends deny <player>", "/friends deny ",
            "Deny a pending request.", false
        );
        this.messages.sendHelpLine(
            sender, "remove", "/friends remove <player>", "/friends remove ",
            "Remove a friend.", false
        );
        this.messages.sendHelpLine(
            sender, "list", "/friends list", "/friends list", "Show all friends.", true
        );
        this.messages.sendHelpLine(
            sender, "online", "/friends online", "/friends online", "Show online friends.", true
        );
        this.messages.sendHelpLine(
            sender, "requests", "/friends requests", "/friends requests",
            "Show pending requests.", true
        );
        this.messages.sendBlank(sender);
    }

    private void sendUsage(CommandSender sender, String subcommand) {
        String sub = subcommand == null ? "" : subcommand.toLowerCase(java.util.Locale.ROOT);
        String usage = switch (sub) {
            case "add" -> "/friends add <player>";
            case "accept" -> "/friends accept <player>";
            case "deny" -> "/friends deny <player>";
            case "remove", "delete", "del" -> "/friends remove <player>";
            case "list" -> "/friends list";
            case "online" -> "/friends online";
            case "requests" -> "/friends requests";
            default -> "/friends";
        };
        this.messages.send(
            sender,
            "<gray>Usage:</gray> <white>" + usage + "</white>"
        );
    }

    @FunctionalInterface
    private interface TargetAction {

        void run(Player viewer, FriendService.PlayerIdentity target);
    }
}
