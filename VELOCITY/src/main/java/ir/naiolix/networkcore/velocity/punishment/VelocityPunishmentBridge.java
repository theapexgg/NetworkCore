package ir.naiolix.networkcore.velocity.punishment;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.network.DefaultNetworkService;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PunishmentUpdatePayload;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VelocityPunishmentBridge {

    private final ProxyServer proxy;
    private final DefaultNetworkService networkService;
    private final VelocityLogger logger;
    private final Set<UUID> blacklistedPlayers;
    private NetworkSubscription subscription;

    public VelocityPunishmentBridge(
        ProxyServer proxy,
        DefaultNetworkService networkService,
        VelocityLogger logger
    ) {
        this.proxy = proxy;
        this.networkService = networkService;
        this.logger = logger;
        this.blacklistedPlayers = ConcurrentHashMap.newKeySet();
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.PUNISHMENT,
            this::handlePunishmentMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.blacklistedPlayers.clear();
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        if (!this.blacklistedPlayers.contains(event.getPlayer().getUniqueId())) {
            return;
        }

        disconnect(event.getPlayer(), "You are blacklisted from this network.");
    }

    private void handlePunishmentMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.PUNISHMENT_UPDATE) {
            return;
        }

        PayloadCodec.decode(message.payload(), PunishmentUpdatePayload.class)
            .ifPresent(this::handleUpdate);
    }

    private void handleUpdate(PunishmentUpdatePayload payload) {
        if (!"BLACKLIST".equalsIgnoreCase(payload.type())) {
            return;
        }

        Optional<UUID> targetId = uuid(payload.targetId());

        if (targetId.isEmpty()) {
            return;
        }

        if ("revoked".equalsIgnoreCase(payload.action())) {
            this.blacklistedPlayers.remove(targetId.get());
            return;
        }

        if (!"created".equalsIgnoreCase(payload.action()) || !payload.active()) {
            return;
        }

        this.blacklistedPlayers.add(targetId.get());
        this.proxy.getPlayer(targetId.get())
            .ifPresent(player -> disconnect(player, payload));
    }

    private void disconnect(Player player, PunishmentUpdatePayload payload) {
        this.logger.info(
            "Disconnecting {} from proxy after global network blacklist {}.",
            player.getUsername(),
            payload.punishmentId()
        );
        disconnect(player, "You are blacklisted from this network.", payload.reason());
    }

    private void disconnect(Player player, String title) {
        disconnect(player, title, "Network blacklist");
    }

    private void disconnect(Player player, String title, String reason) {
        player.disconnect(Component.text()
            .append(Component.text(title, NamedTextColor.RED))
            .append(Component.newline())
            .append(Component.text("Reason: ", NamedTextColor.GRAY))
            .append(Component.text(reason == null ? "Network blacklist" : reason, NamedTextColor.WHITE))
            .build());
    }

    private Optional<UUID> uuid(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
