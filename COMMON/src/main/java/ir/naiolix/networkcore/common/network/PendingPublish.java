package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;

import java.util.UUID;

record PendingPublish(
    UUID id,
    NetworkChannel channel,
    NetworkMessageType type,
    String targetNode,
    String payload,
    long createdAtEpochMilli
) {
}
