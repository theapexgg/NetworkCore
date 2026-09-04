package ir.naiolix.networkcore.core.cores.grant.service;

import ir.naiolix.networkcore.api.grant.GrantRecord;
import ir.naiolix.networkcore.api.grant.GrantRequest;
import ir.naiolix.networkcore.api.grant.GrantResult;
import ir.naiolix.networkcore.api.grant.GrantService;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantRankRegistry;
import ir.naiolix.networkcore.core.cores.grant.repository.GrantRepository;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.InheritanceNode;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class GrantServiceImpl implements GrantService {

    private final LuckPermsHook luckPerms;
    private final GrantRepository repository;
    private final GrantRankRegistry ranks;

    public GrantServiceImpl(
        LuckPermsHook luckPerms,
        GrantRepository repository,
        GrantRankRegistry ranks
    ) {
        this.luckPerms = luckPerms;
        this.repository = repository;
        this.ranks = ranks;
    }

    @Override
    public CompletionStage<GrantResult> grant(GrantRequest request) {
        if (this.ranks.find(request.groupName()).isEmpty()) {
            return CompletableFuture.completedFuture(GrantResult.GROUP_NOT_ALLOWED);
        }

        if (request.expiresAt() != null && !request.expiresAt().isAfter(Instant.now())) {
            return CompletableFuture.completedFuture(GrantResult.FAILED);
        }

        return this.luckPerms.api().getUserManager().loadUser(request.targetId())
            .thenCompose(user -> apply(request, user))
            .exceptionally(throwable -> GrantResult.FAILED);
    }

    @Override
    public CompletionStage<List<GrantRecord>> history(UUID targetId, int limit, int skip) {
        return this.repository.history(targetId, limit, skip);
    }

    private CompletionStage<GrantResult> apply(GrantRequest request, User user) {
        InheritanceNode node = createNode(request);
        if (node == null) {
            return CompletableFuture.completedFuture(GrantResult.FAILED);
        }

        user.data().add(node);

        return this.luckPerms.api().getUserManager().saveUser(user)
            .thenCompose(unused -> this.repository.save(request)
                .handle((ignored, throwable) -> {
                    if (throwable == null) {
                        return GrantResult.GRANTED;
                    }

                    user.data().remove(node);
                    this.luckPerms.api().getUserManager().saveUser(user);
                    return GrantResult.FAILED;
                }));
    }

    private InheritanceNode createNode(GrantRequest request) {
        InheritanceNode.Builder builder = InheritanceNode.builder(request.groupName());

        if (request.expiresAt() != null) {
            Duration duration = Duration.between(Instant.now(), request.expiresAt());

            if (duration.isNegative() || duration.isZero()) {
                return null;
            }

            builder.expiry(duration);
        }

        return builder.build();
    }
}
