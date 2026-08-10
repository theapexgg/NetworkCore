package ir.naiolix.networkcore.core.cores.chat.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatStateService {

    private final Set<UUID> spies;
    private final ConcurrentHashMap<UUID, Instant> lastChat;
    private volatile boolean locked;
    private volatile Duration slowMode;

    public ChatStateService(Duration defaultSlowMode) {
        this.spies = ConcurrentHashMap.newKeySet();
        this.lastChat = new ConcurrentHashMap<>();
        this.slowMode = defaultSlowMode.isNegative() ? Duration.ZERO : defaultSlowMode;
    }

    public boolean locked() {
        return this.locked;
    }

    public void locked(boolean locked) {
        this.locked = locked;
    }

    public Duration slowMode() {
        return this.slowMode;
    }

    public void slowMode(Duration slowMode) {
        Duration value = slowMode == null || slowMode.isNegative()
            ? Duration.ZERO
            : slowMode;
        this.slowMode = value;
    }

    public boolean toggleSpy(UUID playerId) {
        if (this.spies.remove(playerId)) {
            return false;
        }

        this.spies.add(playerId);
        return true;
    }

    public boolean spying(UUID playerId) {
        return this.spies.contains(playerId);
    }

    public Duration remainingSlow(UUID playerId, Duration delay) {
        if (delay == null || delay.isZero() || delay.isNegative()) {
            return Duration.ZERO;
        }

        Instant now = Instant.now();
        Instant previous = this.lastChat.get(playerId);

        if (previous == null) {
            return Duration.ZERO;
        }

        Duration elapsed = Duration.between(previous, now);

        if (elapsed.compareTo(delay) >= 0) {
            return Duration.ZERO;
        }

        return delay.minus(elapsed);
    }

    public void markChat(UUID playerId) {
        this.lastChat.put(playerId, Instant.now());
    }

    public void clear(UUID playerId) {
        this.spies.remove(playerId);
        this.lastChat.remove(playerId);
    }

    public void clearAll() {
        this.spies.clear();
        this.lastChat.clear();
        this.locked = false;
        this.slowMode = Duration.ZERO;
    }
}
