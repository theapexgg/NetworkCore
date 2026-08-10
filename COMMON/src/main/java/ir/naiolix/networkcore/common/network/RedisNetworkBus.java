package ir.naiolix.networkcore.common.network;

import io.lettuce.core.api.StatefulRedisConnection;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageListener;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.server.ServerIdentity;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArraySet;

public final class RedisNetworkBus {

    private final RedisBusSettings settings;
    private final TaskExecutor executor;
    private final NetworkTransportLogger logger;
    private final NetworkDeduplicator deduplicator;
    private final Map<NetworkChannel, CopyOnWriteArraySet<NetworkMessageListener>> listeners;
    private final NetworkOutboundBuffer outboundBuffer;
    private final NetworkFrameFactory frames;
    private final RedisConnectionManager connections;
    private volatile RedisBusTuning tuning;

    public RedisNetworkBus(
        RedisBusSettings settings,
        TaskExecutor executor,
        NetworkTransportLogger logger
    ) {
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
        this.tuning = settings.tuning();
        this.deduplicator = new NetworkDeduplicator(
            this.tuning.deduplicationCapacity(),
            this.tuning.deduplicationTtl()
        );
        this.listeners = createListeners();
        this.outboundBuffer = new NetworkOutboundBuffer(this.tuning.outboundQueueCapacity());
        this.frames = new NetworkFrameFactory(settings);

        NetworkInboundDispatcher inbound = new NetworkInboundDispatcher(
            settings,
            executor,
            logger,
            this.frames,
            this.deduplicator,
            this.listeners
        );
        String[] channels = Arrays.stream(NetworkChannel.values())
            .map(this::redisChannel)
            .toArray(String[]::new);

        this.connections = new RedisConnectionManager(
            settings.redisUri(),
            settings.localIdentity().nodeId(),
            channels,
            executor,
            logger,
            () -> this.tuning.reconnectDelay(),
            inbound::accept,
            this::flushOutboundQueue
        );
    }

    public void start() {
        this.connections.start();
    }

    public void reconfigure(RedisBusTuning tuning) {
        this.tuning = Objects.requireNonNull(tuning, "tuning");
        this.deduplicator.reconfigure(
            tuning.deduplicationCapacity(),
            tuning.deduplicationTtl()
        );
        this.outboundBuffer.reconfigure(tuning.outboundQueueCapacity());
    }

    public CompletionStage<NetworkPublishResult> publish(
        NetworkChannel channel,
        NetworkMessageType type,
        String targetNode,
        String payload
    ) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(payload, "payload");

        PendingPublish pending = new PendingPublish(
            UUID.randomUUID(),
            channel,
            type,
            normalizeTarget(targetNode),
            payload,
            System.currentTimeMillis()
        );

        if (this.connections.state() != NetworkTransportState.ONLINE) {
            return CompletableFuture.completedFuture(this.outboundBuffer.offer(pending));
        }

        return send(pending);
    }

    public NetworkSubscription subscribe(
        NetworkChannel channel,
        NetworkMessageListener listener
    ) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(listener, "listener");

        CopyOnWriteArraySet<NetworkMessageListener> channelListeners =
            this.listeners.get(channel);

        channelListeners.add(listener);

        return new DefaultNetworkSubscription(
            channel,
            () -> channelListeners.remove(listener)
        );
    }

    public NetworkTransportState state() {
        return this.connections.state();
    }

    public ServerIdentity localIdentity() {
        return this.settings.localIdentity();
    }

    public int queuedMessages() {
        return this.outboundBuffer.size();
    }

    public void stop() {
        this.connections.stop();
        this.outboundBuffer.clear();
        this.deduplicator.clear();
    }

    private CompletionStage<NetworkPublishResult> send(PendingPublish pending) {
        StatefulRedisConnection<String, String> connection = this.connections.publishing();

        if (connection == null || !connection.isOpen()) {
            this.connections.reconnect();
            return CompletableFuture.completedFuture(this.outboundBuffer.offer(pending));
        }

        String encoded = this.frames.encode(pending);
        CompletableFuture<NetworkPublishResult> result = new CompletableFuture<>();

        connection.async().publish(redisChannel(pending.channel()), encoded)
            .whenComplete((subscribers, throwable) -> completePublish(pending, result, throwable));

        return result;
    }

    private void completePublish(
        PendingPublish pending,
        CompletableFuture<NetworkPublishResult> result,
        Throwable throwable
    ) {
        if (throwable == null) {
            result.complete(NetworkPublishResult.PUBLISHED);
            return;
        }

        NetworkPublishResult queued = this.outboundBuffer.offer(pending);
        result.complete(queued == NetworkPublishResult.QUEUED
            ? queued
            : NetworkPublishResult.FAILED);
        this.logger.error("Redis publish failed for channel {}.", pending.channel());
        this.connections.fail(throwable);
    }

    private void flushOutboundQueue() {
        if (this.connections.state() != NetworkTransportState.ONLINE) {
            return;
        }

        int batchLimit = Math.min(this.tuning.outboundQueueCapacity(), 1024);

        for (int index = 0; index < batchLimit; index++) {
            PendingPublish pending = this.outboundBuffer.poll();

            if (pending == null) {
                return;
            }

            send(pending);
        }

        if (!this.outboundBuffer.isEmpty()) {
            this.executor.execute(this::flushOutboundQueue);
        }
    }

    private String normalizeTarget(String targetNode) {
        if (targetNode == null || targetNode.isBlank()) {
            return "*";
        }

        return targetNode.trim();
    }

    private String redisChannel(NetworkChannel channel) {
        return this.settings.namespace() + ":" + channel.key();
    }

    private Map<NetworkChannel, CopyOnWriteArraySet<NetworkMessageListener>> createListeners() {
        Map<NetworkChannel, CopyOnWriteArraySet<NetworkMessageListener>> created =
            new EnumMap<>(NetworkChannel.class);

        for (NetworkChannel channel : NetworkChannel.values()) {
            created.put(channel, new CopyOnWriteArraySet<>());
        }

        return created;
    }
}
