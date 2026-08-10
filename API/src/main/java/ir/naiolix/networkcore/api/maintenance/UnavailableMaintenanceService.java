package ir.naiolix.networkcore.api.maintenance;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableMaintenanceService implements MaintenanceService {
    INSTANCE;

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public CompletionStage<Void> setEnabled(boolean enabled, String issuerName, String reason) {
        return failed();
    }

    @Override
    public CompletionStage<Void> addBypass(String playerName, String issuerName) {
        return failed();
    }

    private CompletionStage<Void> failed() {
        CompletableFuture<Void> future = new CompletableFuture<>();
        IllegalStateException exception = new IllegalStateException(
            "Maintenance service is unavailable."
        );
        future.completeExceptionally(exception);
        return future;
    }
}
