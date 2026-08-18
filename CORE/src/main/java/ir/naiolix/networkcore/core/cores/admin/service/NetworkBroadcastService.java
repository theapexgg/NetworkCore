package ir.naiolix.networkcore.core.cores.admin.service;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.payload.NetworkBroadcastPayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class NetworkBroadcastService {

    private static final String FORMAT = "<gold><bold>NetworkCore</bold>"
        + "</gold> <gray>›</gray> <gray>{message}</gray>";

    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final MiniMessage miniMessage;
    private NetworkSubscription subscription;

    public NetworkBroadcastService(NetworkCorePlugin plugin, NetworkService network) {
        this.plugin = plugin;
        this.network = network;
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void start() {
        this.subscription = this.network.subscribe(NetworkChannel.BROADCAST, this::handle);
    }

    public void stop() {
        if (this.subscription != null) {
            this.subscription.close();
            this.subscription = null;
        }
    }

    public void publish(CommandSender sender, String message) {
        NetworkBroadcastPayload payload = new NetworkBroadcastPayload(
            PayloadKind.NETWORK_BROADCAST,
            message,
            sender.getName(),
            this.network.localServer().nodeId(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.BROADCAST,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void handle(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.NETWORK_BROADCAST) {
            return;
        }

        PayloadCodec.decode(message.payload(), NetworkBroadcastPayload.class)
            .ifPresent(this::deliverAsyncSafe);
    }

    private void deliverAsyncSafe(NetworkBroadcastPayload payload) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> deliver(payload));
    }

    private void deliver(NetworkBroadcastPayload payload) {
        Component component = this.miniMessage.deserialize(
            FORMAT.replace("{message}", escape(payload.message()))
        );
        LegacyText.send(Bukkit.getConsoleSender(), component);

        for (Player player : Bukkit.getOnlinePlayers()) {
            LegacyText.send(player, component);
        }
    }

    private String escape(String input) {
        return input == null ? "" : input.replace("<", "\\<");
    }
}
