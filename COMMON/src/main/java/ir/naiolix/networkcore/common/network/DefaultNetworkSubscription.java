package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkSubscription;

import java.util.concurrent.atomic.AtomicBoolean;

final class DefaultNetworkSubscription implements NetworkSubscription {

    private final NetworkChannel channel;
    private final Runnable closeAction;
    private final AtomicBoolean active;

    DefaultNetworkSubscription(NetworkChannel channel, Runnable closeAction) {
        this.channel = channel;
        this.closeAction = closeAction;
        this.active = new AtomicBoolean(true);
    }

    @Override
    public NetworkChannel channel() {
        return this.channel;
    }

    @Override
    public boolean active() {
        return this.active.get();
    }

    @Override
    public void close() {
        if (this.active.compareAndSet(true, false)) {
            this.closeAction.run();
        }
    }
}
