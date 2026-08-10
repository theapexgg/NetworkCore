package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;

import java.util.UUID;

public record NetworkFrame(
    UUID id,
    int protocolVersion,
    NetworkChannel channel,
    NetworkMessageType type,
    String sourceNode,
    String targetNode,
    long createdAtEpochMilli,
    String payload,
    String signature
) {
}
