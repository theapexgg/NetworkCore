package ir.naiolix.networkcore.core.cores.messaging.mute;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface MuteQueryService {

    CompletionStage<Boolean> muted(UUID playerId);
}
