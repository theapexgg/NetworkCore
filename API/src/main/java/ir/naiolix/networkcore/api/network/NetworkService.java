package ir.naiolix.networkcore.api.network;

import ir.naiolix.networkcore.api.server.ServerIdentity;

import java.util.concurrent.CompletionStage;

public interface NetworkService {

    ServerIdentity localServer();

    boolean transportReady();

    CompletionStage<NetworkPublishResult> publish(
        NetworkChannel channel,
        NetworkMessageType type,
        String targetNode,
        String payload
    );

    NetworkSubscription subscribe(
        NetworkChannel channel,
        NetworkMessageListener listener
    );
}
