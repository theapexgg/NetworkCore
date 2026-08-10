package ir.naiolix.networkcore.velocity.maintenance;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.payload.MaintenanceBypassPayload;
import ir.naiolix.networkcore.common.payload.MaintenanceStatePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class VelocityMaintenanceBridge {

    private final DefaultNetworkService networkService;
    private final Set<String> bypassNames;
    private volatile boolean enabled;
    private NetworkSubscription subscription;

    public VelocityMaintenanceBridge(DefaultNetworkService networkService) {
        this.networkService = networkService;
        this.bypassNames = ConcurrentHashMap.newKeySet();
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.MAINTENANCE,
            this::handleMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.bypassNames.clear();
    }

    @Subscribe
    public void onServerPreConnect(ServerPreConnectEvent event) {
        if (!this.enabled) {
            return;
        }

        Player player = event.getPlayer();

        if (player.hasPermission("networkcore.maintenance.bypass")
            || this.bypassNames.contains(player.getUsername().toLowerCase(java.util.Locale.ROOT))) {
            return;
        }

        event.setResult(ServerPreConnectEvent.ServerResult.denied());
        player.disconnect(Component.text(
            "The network is currently in maintenance mode.",
            NamedTextColor.RED
        ));
    }

    private void handleMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.MAINTENANCE_STATE) {
            PayloadCodec.decode(message.payload(), MaintenanceStatePayload.class)
                .ifPresent(payload -> this.enabled = payload.enabled());
            return;
        }

        if (envelope.kind() == PayloadKind.MAINTENANCE_BYPASS) {
            PayloadCodec.decode(message.payload(), MaintenanceBypassPayload.class)
                .ifPresent(payload -> this.bypassNames.add(
                    payload.playerName().toLowerCase(java.util.Locale.ROOT)
                ));
        }
    }
}
