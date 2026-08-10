package ir.naiolix.networkcore.core.cores.punishment.service;

import ir.naiolix.networkcore.core.cores.messaging.mute.MuteQueryService;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class PunishmentMuteQueryService implements MuteQueryService {

    private final LocalPunishmentEnforcementService enforcement;

    public PunishmentMuteQueryService(LocalPunishmentEnforcementService enforcement) {
        this.enforcement = enforcement;
    }

    @Override
    public CompletionStage<Boolean> muted(UUID playerId) {
        return CompletableFuture.completedFuture(this.enforcement.muted(playerId));
    }
}
