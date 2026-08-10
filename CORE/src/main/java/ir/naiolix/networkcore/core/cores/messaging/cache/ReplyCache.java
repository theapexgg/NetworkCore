package ir.naiolix.networkcore.core.cores.messaging.cache;

import ir.naiolix.networkcore.core.cores.messaging.model.ReplyTarget;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ReplyCache {

    private final ConcurrentHashMap<UUID, ReplyTarget> replies;

    public ReplyCache() {
        this.replies = new ConcurrentHashMap<>();
    }

    public void remember(UUID ownerId, ReplyTarget target) {
        this.replies.put(ownerId, target);
    }

    public Optional<ReplyTarget> find(UUID ownerId, Duration ttl) {
        ReplyTarget target = this.replies.get(ownerId);

        if (target == null) {
            return Optional.empty();
        }

        Instant oldest = Instant.now().minus(ttl);

        if (target.updatedAt().isBefore(oldest)) {
            this.replies.remove(ownerId, target);
            return Optional.empty();
        }

        return Optional.of(target);
    }

    public void clear(UUID ownerId) {
        this.replies.remove(ownerId);
    }

    public void clear() {
        this.replies.clear();
    }
}
