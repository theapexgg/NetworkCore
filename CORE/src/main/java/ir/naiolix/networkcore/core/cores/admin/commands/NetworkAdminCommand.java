package ir.naiolix.networkcore.core.cores.admin.commands;
import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.server.NetworkServerSnapshot;
import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.common.payload.NetworkPlayerSendPayload;
import ir.naiolix.networkcore.common.payload.NetworkServerSendAllPayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.admin.service.NetworkBroadcastService;
import ir.naiolix.networkcore.core.cores.admin.service.NetworkDiagnosticsService;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.staff.StaffCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
@CommandSpec(
    name = "network",
    permission = "networkcore.network.use",
    description = "Manage NetworkCore network utilities.",
    senderTypes = {SenderType.ALL}
)
public final class NetworkAdminCommand extends AbstractCommand {
    private static final UUID CONSOLE_ID = new UUID(0L, 0L);
    private static final String PREFIX = "<gold><bold>NetworkCore</bold>"
        + "</gold> <gray>›</gray> ";
    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final NetworkBroadcastService broadcasts;
    private final NetworkDiagnosticsService diagnostics;
    private final MiniMessage miniMessage;
    public NetworkAdminCommand(
        NetworkCorePlugin plugin,
        NetworkService network,
        NetworkBroadcastService broadcasts
    ) {
        this.plugin = plugin;
        this.network = network;
        this.broadcasts = broadcasts;
        this.diagnostics = new NetworkDiagnosticsService(network);
        this.miniMessage = MiniMessage.miniMessage();
    }
    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        if (arguments.size() <= 1) {
            builder.addSuggests(1, List.of(
                "status",
                "servers",
                "info",
                "send",
                "sendall",
                "broadcast",
                "alert",
                "diagnostics",
                "players",
                "import-apex",
                "reload",
                "help"
            ));
            return builder.build();
        }
        String action = arguments.getFirst().toLowerCase(Locale.ROOT);
        if (arguments.size() == 2 && action.equals("info")) {
            suggestServers(builder, 2);
        }
        if (arguments.size() == 2 && action.equals("send")) {
            suggestPlayers(builder, 2);
        }
        if (arguments.size() == 3 && action.equals("send")) {
            suggestServers(builder, 3);
        }

        if (arguments.size() == 2 && action.equals("sendall")) {
            suggestServers(builder, 2);
        }
        if (arguments.size() == 2 && action.equals("import-apex")) {
            builder.addSuggests(2, List.of("apexcore", "confirm"));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            help(sender);
            return;
        }

        String action = arguments.getFirst().toLowerCase(Locale.ROOT);

        switch (action) {
            case "status", "servers" -> sendStatus(sender);
            case "info" -> sendInfo(sender, arguments);
            case "broadcast" -> handleBroadcast(sender, arguments);
            case "alert" -> handleAlert(sender, arguments);
            case "send" -> handleSend(sender, arguments);
            case "sendall" -> handleSendAll(sender, arguments);
            case "diagnostics" -> sendDiagnostics(sender);
            case "players" -> sendPlayers(sender);
            case "import-apex" -> handleImportApex(sender, arguments);
            case "reload" -> handleReload(sender);
            case "help" -> help(sender);
            default -> failed(sender, arguments, Failed.INVALID_ARGUMENT);
        }
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        String action = arguments.isEmpty() ? "" : arguments.getFirst().toLowerCase(Locale.ROOT);
        send(sender, usage(action));
    }

    @Override
    public void help(CommandSender sender) {
        send(sender, "<gray>Use <yellow>/network <action></yellow>."
            + " <dark_gray>Actions: status, info, send, broadcast, import-apex, reload.</dark_gray>");
    }

    private void sendStatus(CommandSender sender) {
        Collection<NetworkServerSnapshot> servers = PlayerCore.getInstance().servers().servers();
        send(sender, "<gold><bold>Network</bold></gold> "
            + "<gray>|</gray> <dark_gray>Backend status</dark_gray>");

        if (servers.isEmpty()) {
            send(sender, "<red>No backend heartbeat has been received yet.</red>");
            return;
        }

        for (NetworkServerSnapshot server : servers) {
            send(sender, serverLine(server));
        }
    }

    private void sendInfo(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<NetworkServerSnapshot> optional = PlayerCore.getInstance()
            .servers()
            .findServer(arguments.get(1));

        if (optional.isEmpty()) {
            send(sender, "<red>That server is not known by the network registry.</red>");
            return;
        }

        NetworkServerSnapshot server = optional.get();
        send(sender, "<gold><bold>Server</bold></gold> "
            + "<gray>|</gray> <yellow>" + safe(server.displayName()) + "</yellow>");
        send(sender, "<gray>ID:</gray> <white>" + safe(server.serverId()) + "</white>");
        send(sender, "<gray>Status:</gray> <yellow>" + server.status().name() + "</yellow>");
        send(sender, "<gray>Players:</gray> <yellow>" + server.onlinePlayers() + "</yellow>");
        send(sender, "<gray>TPS:</gray> <yellow>" + rounded(server.tps()) + "</yellow>");
        send(sender, "<gray>Visible:</gray> <yellow>" + server.publiclyVisible() + "</yellow>");
        send(sender, "<gray>Last heartbeat:</gray> <yellow>" + heartbeatAge(server)
            + "</yellow>");
    }

    private void handleBroadcast(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String message = String.join(" ", arguments.subList(1, arguments.size()));
        this.broadcasts.publish(sender, message);
        send(sender, "<gray>Broadcast sent across the network.</gray>");
    }

    private void handleAlert(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        StaffCore staff = StaffCore.current();

        if (staff == null || !staff.available()) {
            send(sender, "<red>Staff communication is not available.</red>");
            return;
        }

        String message = String.join(" ", arguments.subList(1, arguments.size()));
        staff.staff().publish(StaffChannel.HELPOP, senderId(sender), senderName(sender), message);
        send(sender, "<gray>Staff alert sent across the network.</gray>");
    }

    private void handleSend(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 3) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String playerName = VisibilityNames.lookupName(arguments.get(1));
        Optional<NetworkPlayerSnapshot> player = PlayerCore.getInstance()
            .players()
            .findOnline(playerName)
            .toCompletableFuture()
            .getNow(Optional.empty());

        if (player.isEmpty()) {
            send(sender, "<red>That player is not online on the network.</red>");
            return;
        }

        Optional<String> server = PlayerCore.getInstance().servers().resolveInput(arguments.get(2));

        if (server.isEmpty()) {
            send(sender, "<red>That target server is not known.</red>");
            return;
        }

        publishPlayerSend(sender, player.get(), server.get());
        send(sender, "<gray>Sending <yellow>" + safe(VisibilityNames.visibleName(
            player.get().uniqueId(),
            player.get().name()
        )) + "</yellow> to "
            + "<yellow>" + safe(PlayerCore.getInstance().servers().displayName(server.get()))
            + "</yellow>.</gray>");
    }

    private void handleSendAll(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<String> target = PlayerCore.getInstance().servers().resolveInput(arguments.get(1));

        if (target.isEmpty()) {
            send(sender, "<red>That target server is not known.</red>");
            return;
        }

        String source = this.network.localServer().nodeId();
        NetworkServerSendAllPayload payload = new NetworkServerSendAllPayload(
            PayloadKind.NETWORK_SERVER_SEND_ALL,
            source,
            target.get(),
            sender.getName(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        );
        send(sender, "<gray>Sending players from this backend to <yellow>"
            + safe(PlayerCore.getInstance().servers().displayName(target.get()))
            + "</yellow>.</gray>");
    }

    private void handleImportApex(CommandSender sender, List<String> arguments) {
        if (!sender.hasPermission("networkcore.network.import")) {
            send(sender, "<red>You do not have permission to import Apex players.</red>");
            return;
        }

        String database = this.plugin.configuration().playerSettings()
            .progression()
            .apexImportDatabase();
        boolean confirmed = false;
        if (arguments.size() >= 2) {
            String second = arguments.get(1).trim();
            if (second.equalsIgnoreCase("confirm")) {
                confirmed = true;
            } else {
                database = second;
                confirmed = arguments.size() >= 3
                    && arguments.get(2).equalsIgnoreCase("confirm");
            }
        }

        if (!confirmed) {
            send(sender, "<gray>This imports Apex <yellow>" + safe(database)
                + ".players</yellow> into NetworkCore (presence + profileXp).</gray>");
            send(sender, "<gray>Run <yellow>/network import-apex "
                + safe(database) + " confirm</yellow> to proceed.</gray>");
            return;
        }

        send(sender, "<gray>Importing Apex players from <yellow>"
            + safe(database) + "</yellow>...</gray>");
        PlayerCore.getInstance().imports().importAll(database).whenComplete((result, error) -> {
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                if (error != null) {
                    send(sender, "<red>Import failed: "
                        + safe(error.getMessage()) + "</red>");
                    return;
                }
                send(sender, "<gray>Import complete from <yellow>"
                    + safe(result.sourceDatabase()) + "</yellow>: "
                    + "<white>" + result.imported() + "</white> imported, "
                    + "<white>" + result.failed() + "</white> failed, "
                    + "<white>" + result.scanned() + "</white> scanned.</gray>");
            });
        });
    }

    private void handleReload(CommandSender sender) {
        this.plugin.reload();
        send(sender, "<gray>Safe configuration reloaded.</gray>");
    }

    private void sendDiagnostics(CommandSender sender) {
        this.diagnostics.diagnostics().forEach(line -> send(sender, line));
    }

    private void sendPlayers(CommandSender sender) {
        this.diagnostics.playerLines().forEach(line -> send(sender, line));
    }

    private void publishPlayerSend(
        CommandSender sender,
        NetworkPlayerSnapshot player,
        String targetServer
    ) {
        NetworkPlayerSendPayload payload = new NetworkPlayerSendPayload(
            PayloadKind.NETWORK_PLAYER_SEND,
            player.uniqueId().toString(),
            player.name(),
            targetServer,
            sender.getName(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void suggestPlayers(SuggestsBuilder builder, int index) {
        VisibilityNames.suggestNetwork(
            null,
            PlayerCore.getInstance().players().onlinePlayers(),
            false
        ).forEach(name -> builder.addSuggest(index, name));
    }

    private void suggestServers(SuggestsBuilder builder, int index) {
        PlayerCore.getInstance().servers().servers()
            .stream()
            .filter(NetworkServerSnapshot::publiclyVisible)
            .map(NetworkServerSnapshot::displayName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .forEach(name -> builder.addSuggest(index, name));
    }

    private String serverLine(NetworkServerSnapshot server) {
        return "<gray>•</gray> <yellow>" + safe(server.displayName()) + "</yellow> "
            + "<gray>|</gray> <gray>" + server.status().name()
            + "</gray> <gray>|</gray> <white>" + server.onlinePlayers()
            + "</white><gray> players</gray> <gray>|</gray> <white>"
            + rounded(server.tps()) + "</white><gray> TPS</gray>";
    }

    private String heartbeatAge(NetworkServerSnapshot server) {
        long seconds = heartbeatSeconds(server);

        if (seconds < 0L) {
            return "never";
        }

        return seconds + "s ago";
    }

    private long heartbeatSeconds(NetworkServerSnapshot server) {
        Instant heartbeat = server.lastHeartbeat();

        if (heartbeat == null) {
            return -1L;
        }

        return Math.max(0L, Duration.between(heartbeat, Instant.now()).toSeconds());
    }

    private UUID senderId(CommandSender sender) {
        if (sender instanceof Player player) {
            return player.getUniqueId();
        }

        return CONSOLE_ID;
    }

    private String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private String usage(String action) {
        return switch (action) {
            case "info" -> "<gray>Use <yellow>/network info <server></yellow>.";
            case "send" -> "<gray>Use <yellow>/network send <player> <server></yellow>.";
            case "sendall" -> "<gray>Use <yellow>/network sendall <server></yellow>.";
            case "broadcast" -> "<gray>Use <yellow>/network broadcast <message></yellow>.";
            case "alert" -> "<gray>Use <yellow>/network alert <message></yellow>.";
            case "import-apex" -> "<gray>Use <yellow>/network import-apex [database] confirm</yellow>.";
            case "reload" -> "<gray>Use <yellow>/network reload</yellow>.";
            case "players" -> "<gray>Use <yellow>/network players</yellow>.";
            case "diagnostics" -> "<gray>Use <yellow>/network diagnostics</yellow>.";
            default -> "<gray>Use <yellow>/network <action></yellow>.";
        };
    }

    private void send(CommandSender sender, String message) {
        sender.sendMessage(this.miniMessage.deserialize(message));
    }

    private String rounded(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private String safe(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }
}
