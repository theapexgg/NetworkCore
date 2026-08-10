package ir.naiolix.networkcore.core.cores.player.service;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PlayerTransferRequestPayload;
import ir.naiolix.networkcore.core.cores.player.server.ServerRegistry;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.concurrent.CompletionStage;

public final class ServerTransferService {

    private final NetworkService networkService;
    private final ServerRegistry serverRegistry;
    private final PlayerNetworkApiService players;

    public ServerTransferService(
        NetworkService networkService,
        ServerRegistry serverRegistry,
        PlayerNetworkApiService players
    ) {
        this.networkService = networkService;
        this.serverRegistry = serverRegistry;
        this.players = players;
    }

    public boolean isKnown(String serverId) {
        return this.serverRegistry.known(serverId);
    }

    public boolean isCurrentServer(String serverId) {
        return currentServerId().equalsIgnoreCase(serverId);
    }

    public CompletionStage<NetworkPublishResult> request(
        Player player,
        String targetServer,
        boolean staffRequest
    ) {
        String fromServer = currentServerId(player);
        PlayerTransferRequestPayload payload = new PlayerTransferRequestPayload(
            PayloadKind.PLAYER_TRANSFER_REQUEST,
            player.getUniqueId().toString(),
            player.getName(),
            targetServer,
            fromServer,
            staffRequest,
            System.currentTimeMillis()
        );

        return this.networkService.publish(
            NetworkChannel.PLAYER_STATE,
            NetworkMessageType.COMMAND,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private String currentServerId(Player player) {
        return this.players.findOnline(player.getUniqueId())
            .toCompletableFuture()
            .getNow(Optional.empty())
            .map(NetworkPlayerSnapshot::serverId)
            .filter(value -> !value.isBlank())
            .orElseGet(this::currentServerId);
    }

    private String currentServerId() {
        Optional<String> resolved = this.serverRegistry.resolveInput(
            this.networkService.localServer().nodeId()
        );
        return resolved.orElse(this.networkService.localServer().nodeId());
    }
}
