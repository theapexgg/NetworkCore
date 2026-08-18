package ir.naiolix.networkcore.common.network;

import io.lettuce.core.RedisClient;
import io.lettuce.core.metrics.CommandLatencyRecorder;
import io.lettuce.core.resource.ClientResources;
import io.lettuce.core.resource.DefaultClientResources;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class RedisConnectionManager {

    private final String redisUri;
    private final String localNodeId;
    private final String[] channels;
    private final TaskExecutor executor;
    private final NetworkTransportLogger logger;
    private final Supplier<Duration> reconnectDelay;
    private final Consumer<String> inboundConsumer;
    private final Runnable onlineAction;
    private final AtomicReference<NetworkTransportState> state;
    private final AtomicBoolean connecting;
    private final AtomicBoolean reconnectScheduled;
    private volatile ClientResources clientResources;
    private volatile RedisClient client;
    private volatile StatefulRedisConnection<String, String> publishing;
    private volatile StatefulRedisPubSubConnection<String, String> subscribing;

    RedisConnectionManager(
        String redisUri,
        String localNodeId,
        String[] channels,
        TaskExecutor executor,
        NetworkTransportLogger logger,
        Supplier<Duration> reconnectDelay,
        Consumer<String> inboundConsumer,
        Runnable onlineAction
    ) {
        this.redisUri = Objects.requireNonNull(redisUri, "redisUri");
        this.localNodeId = Objects.requireNonNull(localNodeId, "localNodeId");
        this.channels = channels.clone();
        this.executor = executor;
        this.logger = logger;
        this.reconnectDelay = reconnectDelay;
        this.inboundConsumer = inboundConsumer;
        this.onlineAction = onlineAction;
        this.state = new AtomicReference<>(NetworkTransportState.STOPPED);
        this.connecting = new AtomicBoolean();
        this.reconnectScheduled = new AtomicBoolean();
    }

    void start() {
        NetworkTransportState current = this.state.get();

        if (current != NetworkTransportState.STOPPED
            && current != NetworkTransportState.OFFLINE) {
            return;
        }

        this.state.set(NetworkTransportState.OFFLINE);
        scheduleConnectAttempt();
    }

    NetworkTransportState state() {
        return this.state.get();
    }

    StatefulRedisConnection<String, String> publishing() {
        return this.publishing;
    }

    void reconnect() {
        NetworkTransportState current = this.state.get();

        if (current == NetworkTransportState.CLOSING
            || current == NetworkTransportState.STOPPED) {
            return;
        }

        this.state.set(NetworkTransportState.OFFLINE);
        scheduleReconnect();
    }

    void fail(Throwable throwable) {
        if (!markOfflineFromFailure()) {
            return;
        }

        boolean accepted = this.executor.execute(() -> handleFailure(throwable));

        if (!accepted) {
            this.logger.error("Redis failure cleanup was deferred because workers are full.");
            scheduleReconnect();
        }
    }

    void stop() {
        NetworkTransportState previous = this.state.getAndSet(NetworkTransportState.CLOSING);

        if (previous == NetworkTransportState.STOPPED) {
            return;
        }

        closeConnections();
        shutdownClient();
        this.reconnectScheduled.set(false);
        this.state.set(NetworkTransportState.STOPPED);
    }

    private void scheduleConnectAttempt() {
        boolean accepted = this.executor.execute(this::connectAttempt);

        if (!accepted) {
            this.state.set(NetworkTransportState.OFFLINE);
            scheduleReconnect();
        }
    }

    private void connectAttempt() {
        if (!this.connecting.compareAndSet(false, true)) {
            return;
        }

        try {
            NetworkTransportState current = this.state.get();

            if (current == NetworkTransportState.ONLINE
                || current == NetworkTransportState.CONNECTING
                || current == NetworkTransportState.CLOSING) {
                return;
            }

            this.state.set(NetworkTransportState.CONNECTING);
            connectRedis();
        } catch (Throwable throwable) {
            fail(throwable);
        } finally {
            this.connecting.set(false);
        }
    }

    private void connectRedis() {
        closeConnections();
        RedisClient activeClient = ensureClient();
        StatefulRedisConnection<String, String> publishConnection = activeClient.connect();
        StatefulRedisPubSubConnection<String, String> subscribeConnection =
            activeClient.connectPubSub();

        subscribeConnection.addListener(new RedisPubSubAdapter<String, String>() {
            @Override
            public void message(String channel, String message) {
                inboundConsumer.accept(message);
            }
        });

        this.publishing = publishConnection;
        this.subscribing = subscribeConnection;

        subscribeConnection.async().subscribe(this.channels).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                fail(throwable);
                return;
            }

            if (!isCurrentConnection(subscribeConnection)) {
                closePair(publishConnection, subscribeConnection);
                return;
            }

            this.state.set(NetworkTransportState.ONLINE);
            this.reconnectScheduled.set(false);
            this.logger.info("Redis network transport is online for {}.", this.localNodeId);
            this.onlineAction.run();
        });
    }

    private boolean markOfflineFromFailure() {
        while (true) {
            NetworkTransportState current = this.state.get();

            if (current == NetworkTransportState.OFFLINE
                || current == NetworkTransportState.CLOSING
                || current == NetworkTransportState.STOPPED) {
                return false;
            }

            if (this.state.compareAndSet(current, NetworkTransportState.OFFLINE)) {
                return true;
            }
        }
    }

    private void handleFailure(Throwable throwable) {
        closeConnections();
        this.logger.warning(
            "Redis network transport is offline; reconnect will retry in the background."
        );
        scheduleReconnect();
    }

    private boolean isCurrentConnection(
        StatefulRedisPubSubConnection<String, String> connection
    ) {
        return this.state.get() == NetworkTransportState.CONNECTING
            && this.subscribing == connection;
    }

    private RedisClient ensureClient() {
        RedisClient existing = this.client;

        if (existing != null) {
            return existing;
        }

        synchronized (this) {
            if (this.client == null) {
                ClientResources resources = DefaultClientResources.builder()
                    .commandLatencyRecorder(CommandLatencyRecorder.disabled())
                    .build();
                this.clientResources = resources;
                this.client = RedisClient.create(resources, this.redisUri);
            }

            return this.client;
        }
    }

    private void scheduleReconnect() {
        NetworkTransportState current = this.state.get();

        if (current == NetworkTransportState.CLOSING
            || current == NetworkTransportState.STOPPED
            || !this.reconnectScheduled.compareAndSet(false, true)) {
            return;
        }

        try {
            this.executor.schedule(() -> {
                this.reconnectScheduled.set(false);
                scheduleConnectAttempt();
            }, this.reconnectDelay.get());
        } catch (RuntimeException exception) {
            this.reconnectScheduled.set(false);
            this.logger.warning("Unable to schedule Redis reconnect.");
        }
    }

    private synchronized void closeConnections() {
        StatefulRedisPubSubConnection<String, String> subscribeConnection = this.subscribing;
        StatefulRedisConnection<String, String> publishConnection = this.publishing;
        this.subscribing = null;
        this.publishing = null;

        closePair(publishConnection, subscribeConnection);
    }

    private void closePair(
        StatefulRedisConnection<String, String> publishConnection,
        StatefulRedisPubSubConnection<String, String> subscribeConnection
    ) {
        if (subscribeConnection != null) {
            try {
                subscribeConnection.close();
            } catch (RuntimeException ignored) {
            }
        }

        if (publishConnection != null) {
            try {
                publishConnection.close();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void shutdownClient() {
        RedisClient currentClient = this.client;
        ClientResources currentResources = this.clientResources;
        this.client = null;
        this.clientResources = null;

        if (currentClient != null) {
            try {
                currentClient.shutdown();
            } catch (RuntimeException ignored) {
            }
        }

        if (currentResources != null) {
            try {
                currentResources.shutdown();
            } catch (RuntimeException ignored) {
            }
        }
    }
}
