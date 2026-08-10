package ir.naiolix.networkcore.api.network;

public interface NetworkSubscription extends AutoCloseable {

    NetworkChannel channel();

    boolean active();

    @Override
    void close();
}
