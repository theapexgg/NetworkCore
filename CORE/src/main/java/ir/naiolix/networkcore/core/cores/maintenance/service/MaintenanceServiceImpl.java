package ir.naiolix.networkcore.core.cores.maintenance.service;

import ir.naiolix.networkcore.util.compat.PlayerCompat;

import ir.naiolix.networkcore.api.maintenance.MaintenanceService;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.payload.MaintenanceBypassPayload;
import ir.naiolix.networkcore.common.payload.MaintenanceStatePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.NetworkCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

public final class MaintenanceServiceImpl implements MaintenanceService {

    private final NetworkService network;
    private final Set<String> bypassNames;
    private volatile boolean enabled;
    private NetworkSubscription subscription;

    public MaintenanceServiceImpl(NetworkService network) {
        this.network = network;
        this.bypassNames = ConcurrentHashMap.newKeySet();
    }

    public void start() {
        this.subscription = this.network.subscribe(NetworkChannel.MAINTENANCE, this::handleMessage);
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.bypassNames.clear();
    }

    @Override
    public boolean enabled() {
        return this.enabled;
    }

    @Override
    public CompletionStage<Void> setEnabled(boolean enabled, String issuerName, String reason) {
        this.enabled = enabled;
        MaintenanceStatePayload payload = new MaintenanceStatePayload(
            PayloadKind.MAINTENANCE_STATE,
            enabled,
            issuerName,
            reason == null || reason.isBlank() ? "No Reason" : reason,
            System.currentTimeMillis()
        );
        return this.network.publish(
            NetworkChannel.MAINTENANCE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(result -> null);
    }

    @Override
    public CompletionStage<Void> addBypass(String playerName, String issuerName) {
        this.bypassNames.add(playerName.toLowerCase(java.util.Locale.ROOT));
        MaintenanceBypassPayload payload = new MaintenanceBypassPayload(
            PayloadKind.MAINTENANCE_BYPASS,
            playerName,
            issuerName,
            System.currentTimeMillis()
        );
        return this.network.publish(
            NetworkChannel.MAINTENANCE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(result -> null);
    }

    public boolean bypassed(Player player) {
        return player.hasPermission("networkcore.maintenance.bypass")
            || this.bypassNames.contains(player.getName().toLowerCase(java.util.Locale.ROOT));
    }

    private void handleMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.MAINTENANCE_STATE) {
            PayloadCodec.decode(message.payload(), MaintenanceStatePayload.class)
                .ifPresent(this::handleState);
            return;
        }

        if (envelope.kind() == PayloadKind.MAINTENANCE_BYPASS) {
            PayloadCodec.decode(message.payload(), MaintenanceBypassPayload.class)
                .ifPresent(this::handleBypass);
        }
    }

    private void handleState(MaintenanceStatePayload payload) {
        this.enabled = payload.enabled();

        if (!payload.enabled()) {
            return;
        }

        Bukkit.getScheduler().runTask(NetworkCorePlugin.getInstance(), this::kickWithoutBypass);
    }

    private void kickWithoutBypass() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!bypassed(player)) {
                PlayerCompat.kick(player, "Maintenance mode is active.");
            }
        }
    }

    private void handleBypass(MaintenanceBypassPayload payload) {
        this.bypassNames.add(payload.playerName().toLowerCase(java.util.Locale.ROOT));
    }
}
