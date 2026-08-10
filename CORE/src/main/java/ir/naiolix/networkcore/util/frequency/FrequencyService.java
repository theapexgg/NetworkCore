package ir.naiolix.networkcore.util.frequency;

import ir.naiolix.networkcore.configuration.settings.FrequencySettings;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FrequencyService {

    private final ConcurrentHashMap<FrequencyKey, Long> nextAllowed;
    private volatile FrequencySettings settings;

    public FrequencyService(FrequencySettings settings) {
        this.nextAllowed = new ConcurrentHashMap<>();
        this.settings = settings;
    }

    public boolean allow(UUID playerId, FrequencyType type) {
        return allow(playerId, type, this.settings.defaultInterval());
    }

    public boolean allow(UUID playerId, FrequencyType type, Duration interval) {
        FrequencyKey key = new FrequencyKey(playerId, type);
        long now = System.currentTimeMillis();
        long next = now + Math.max(0L, interval.toMillis());

        while (true) {
            Long existing = this.nextAllowed.get(key);

            if (existing != null && existing > now) {
                return false;
            }

            if (existing == null) {
                if (this.nextAllowed.putIfAbsent(key, next) == null) {
                    return true;
                }

                continue;
            }

            if (this.nextAllowed.replace(key, existing, next)) {
                return true;
            }
        }
    }

    public void reconfigure(FrequencySettings settings) {
        this.settings = settings;
    }

    public String bypassPermission() {
        return this.settings.bypassPermission();
    }

    public void clear(UUID playerId) {
        this.nextAllowed.keySet().removeIf(key -> key.playerId().equals(playerId));
    }

    public void clear() {
        this.nextAllowed.clear();
    }
}
