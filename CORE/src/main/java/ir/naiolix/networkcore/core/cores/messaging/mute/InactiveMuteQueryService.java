package ir.naiolix.networkcore.core.cores.messaging.mute;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum InactiveMuteQueryService implements MuteQueryService {
    INSTANCE;

    @Override
    public CompletionStage<Boolean> muted(UUID playerId) {
        return CompletableFuture.completedFuture(false);
    }
}
