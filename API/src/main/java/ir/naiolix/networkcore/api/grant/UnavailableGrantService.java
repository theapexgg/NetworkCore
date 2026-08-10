package ir.naiolix.networkcore.api.grant;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableGrantService implements GrantService {
    INSTANCE;

    @Override
    public CompletionStage<GrantResult> grant(GrantRequest request) {
        return CompletableFuture.completedFuture(GrantResult.FAILED);
    }

    @Override
    public CompletionStage<List<GrantRecord>> history(UUID targetId, int limit, int skip) {
        return CompletableFuture.completedFuture(List.of());
    }
}
