package ir.naiolix.networkcore.core.cores.messaging.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.common.payload.PrivateMessagePayload;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.cache.ReplyCache;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.model.ReplyTarget;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class PrivateMessageDeliveryService {

    private final NetworkCorePlugin plugin;
    private final ReplyCache replyCache;
    private final Supplier<MessagingSettings> settings;
    private final MessagingMessageService messages;

    public PrivateMessageDeliveryService(
        NetworkCorePlugin plugin,
        ReplyCache replyCache,
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages
    ) {
        this.plugin = plugin;
        this.replyCache = replyCache;
        this.settings = settings;
        this.messages = messages;
    }

    public void deliverPayload(PrivateMessagePayload payload) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            UUID targetId = UUID.fromString(payload.targetId());
            Player player = Bukkit.getPlayer(targetId);

            if (player == null) {
                return;
            }

            UtilityCore core = UtilityCore.current();

            if (core != null && core.visibility() != null
                && core.visibility().isVanished(targetId)) {
                return;
            }

            deliver(player, payload);
        });
    }

    public void sendSenderReceipt(UUID senderId, String targetName, String message) {
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            Player sender = Bukkit.getPlayer(senderId);

            if (sender == null) {
                return;
            }

            this.messages.send(
                sender,
                this.settings.get().messages().privateSent(),
                Map.of("target", targetName, "message", this.messages.userText(message))
            );
        });
    }

    public void rememberReply(UUID ownerId, UUID targetId, String targetName, String serverId) {
        ReplyTarget target = new ReplyTarget(targetId, targetName, serverId, Instant.now());
        this.replyCache.remember(ownerId, target);
    }

    private void deliver(Player player, PrivateMessagePayload payload) {
        UUID senderId = UUID.fromString(payload.senderId());
        this.messages.send(
            player,
            this.settings.get().messages().privateReceived(),
            Map.of(
                "sender",
                VisibilityNames.visibleName(senderId, payload.senderName()),
                "message",
                this.messages.userText(payload.message())
            )
        );
        rememberReply(
            player.getUniqueId(),
            senderId,
            VisibilityNames.visibleName(senderId, payload.senderName()),
            payload.sourceServerId()
        );
    }
}
