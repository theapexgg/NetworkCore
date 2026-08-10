package ir.naiolix.networkcore.api.network;

@FunctionalInterface
public interface NetworkMessageListener {

    void onMessage(NetworkMessage message);
}
