package ir.naiolix.networkcore.core.cores.friends.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.common.payload.FriendRequestPayload;
import ir.naiolix.networkcore.common.payload.FriendsUpdatePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.core.cores.friends.message.FriendMessageService;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;

public final class FriendNotificationService {

    private final NetworkCorePlugin plugin;
    private final NetworkService networkService;
    private final FriendMessageService messages;
    private NetworkSubscription subscription;

    public FriendNotificationService(
        NetworkCorePlugin plugin,
        NetworkService networkService,
        FriendMessageService messages
    ) {
        this.plugin = plugin;
        this.networkService = networkService;
        this.messages = messages;
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.FRIENDS,
            this::handleMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }
    }

    public void publishRequest(
        UUID requesterId,
        String requesterName,
        UUID recipientId
    ) {
        FriendRequestPayload payload = new FriendRequestPayload(
            PayloadKind.FRIEND_REQUEST,
            requesterId.toString(),
            requesterName,
            recipientId.toString(),
            System.currentTimeMillis()
        );
        this.networkService.publish(
            NetworkChannel.FRIENDS,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void handleMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);
        if (envelope == null) {
            return;
        }

        if (envelope.kind() == PayloadKind.FRIEND_REQUEST) {
            PayloadCodec.decode(message.payload(), FriendRequestPayload.class)
                .ifPresent(this::deliverRequest);
            return;
        }

        if (envelope.kind() == PayloadKind.FRIENDS_UPDATE) {
            PayloadCodec.decode(message.payload(), FriendsUpdatePayload.class)
                .ifPresent(this::deliverAccepted);
        }
    }

    private void deliverRequest(FriendRequestPayload payload) {
        UUID recipientId;

        try {
            recipientId = UUID.fromString(payload.recipientId());
        } catch (IllegalArgumentException exception) {
            return;
        }

        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            Player recipient = this.plugin.getServer().getPlayer(recipientId);

            if (recipient != null && recipient.isOnline()) {
                this.messages.sendRequestNotification(recipient, payload.requesterName());
            }
        });
    }

    private void deliverAccepted(FriendsUpdatePayload payload) {
        if (payload.result() == null || !"ACCEPTED".equalsIgnoreCase(payload.result())) {
            return;
        }

        // Actor is playerId (acceptor or auto-accept requester); notify the other party.
        UUID actorId;
        UUID otherId;
        try {
            actorId = UUID.fromString(payload.playerId());
            otherId = UUID.fromString(payload.targetId());
        } catch (RuntimeException exception) {
            return;
        }

        String actorName = payload.playerName() == null ? "Someone" : payload.playerName();
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            Player other = this.plugin.getServer().getPlayer(otherId);
            if (other != null && other.isOnline() && !other.getUniqueId().equals(actorId)) {
                this.messages.send(
                    other,
                    "<gray>You are now friends with <white>{player}</white><gray>.",
                    Map.of("player", this.messages.userText(actorName))
                );
            }

            // Auto-accept path: requester is playerId and recipient is target — recipient already
            // may be the actor when they accepted; also notify playerId when target accepted? covered above.
            // When A requests and B already pending (auto ACCEPTED), A is playerId and B is target —
            // B should be notified: otherId=B, actorName=A. Good.
            // When B accepts, playerId=B, targetId=A — A gets notify. Good.
        });
    }
}
