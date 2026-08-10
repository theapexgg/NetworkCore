package ir.naiolix.networkcore.api.maintenance;

import java.util.concurrent.CompletionStage;

public interface MaintenanceService {

    boolean enabled();

    CompletionStage<Void> setEnabled(boolean enabled, String issuerName, String reason);

    CompletionStage<Void> addBypass(String playerName, String issuerName);
}
