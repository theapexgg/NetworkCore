package ir.naiolix.networkcore.api.grant;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface GrantService {

    CompletionStage<GrantResult> grant(GrantRequest request);

    CompletionStage<List<GrantRecord>> history(UUID targetId, int limit, int skip);
}
