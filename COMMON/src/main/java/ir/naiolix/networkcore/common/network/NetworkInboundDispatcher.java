package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageListener;
import ir.naiolix.networkcore.api.server.ServerIdentity;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArraySet;

final class NetworkInboundDispatcher {

    private final RedisBusSettings settings;
    private final TaskExecutor executor;
    private final NetworkTransportLogger logger;
    private final NetworkFrameFactory frames;
    private final NetworkDeduplicator deduplicator;
    private final Map<NetworkChannel, CopyOnWriteArraySet<NetworkMessageListener>> listeners;

    NetworkInboundDispatcher(
        RedisBusSettings settings,
        TaskExecutor executor,
        NetworkTransportLogger logger,
        NetworkFrameFactory frames,
        NetworkDeduplicator deduplicator,
        Map<NetworkChannel, CopyOnWriteArraySet<NetworkMessageListener>> listeners
    ) {
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
        this.frames = frames;
        this.deduplicator = deduplicator;
        this.listeners = listeners;
    }

    void accept(String rawMessage) {
        boolean accepted = this.executor.execute(() -> dispatch(rawMessage));

        if (!accepted) {
            this.logger.error("Network inbound dispatch queue is full.");
        }
    }

    private void dispatch(String rawMessage) {
        try {
            NetworkFrame frame = this.frames.decode(rawMessage);

            if (!isAccepted(frame)) {
                return;
            }

            NetworkMessage message = toMessage(frame);

            for (NetworkMessageListener listener : this.listeners.get(frame.channel())) {
                dispatchListener(listener, message);
            }
        } catch (RuntimeException exception) {
            this.logger.error("Failed to process inbound network frame.");
            this.logger.print(exception);
        }
    }

    private boolean isAccepted(NetworkFrame frame) {
        if (frame.protocolVersion() != this.settings.protocolVersion()) {
            return false;
        }

        if (!isTarget(frame.targetNode(), this.settings.localIdentity())) {
            return false;
        }

        if (!this.frames.verify(frame)) {
            this.logger.warning("Rejected network frame with invalid signature.");
            return false;
        }

        return this.deduplicator.accept(frame.id());
    }

    private boolean isTarget(String targetNode, ServerIdentity localIdentity) {
        return targetNode.isBlank()
            || targetNode.equals("*")
            || targetNode.equalsIgnoreCase(localIdentity.nodeId());
    }

    private NetworkMessage toMessage(NetworkFrame frame) {
        return new NetworkMessage(
            frame.id(),
            frame.protocolVersion(),
            frame.channel(),
            frame.type(),
            frame.sourceNode(),
            frame.targetNode(),
            Instant.ofEpochMilli(frame.createdAtEpochMilli()),
            frame.payload()
        );
    }

    private void dispatchListener(NetworkMessageListener listener, NetworkMessage message) {
        try {
            listener.onMessage(message);
        } catch (RuntimeException exception) {
            this.logger.error("Network message listener failed on {}.", message.channel());
            this.logger.print(exception);
        }
    }
}
