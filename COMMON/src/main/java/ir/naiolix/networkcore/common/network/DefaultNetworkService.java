package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageListener;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.server.ServerIdentity;

import java.util.concurrent.CompletionStage;

public final class DefaultNetworkService implements NetworkService {

    private final RedisNetworkBus bus;

    public DefaultNetworkService(RedisNetworkBus bus) {
        this.bus = bus;
    }

    @Override
    public ServerIdentity localServer() {
        return this.bus.localIdentity();
    }

    @Override
    public boolean transportReady() {
        return this.bus.state() == NetworkTransportState.ONLINE;
    }

    @Override
    public CompletionStage<NetworkPublishResult> publish(
        NetworkChannel channel,
        NetworkMessageType type,
        String targetNode,
        String payload
    ) {
        return this.bus.publish(channel, type, targetNode, payload);
    }

    @Override
    public NetworkSubscription subscribe(
        NetworkChannel channel,
        NetworkMessageListener listener
    ) {
        return this.bus.subscribe(channel, listener);
    }
}
