package ir.naiolix.networkcore.core.cores.punishment.cache;

import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ActivePunishmentCache {

    private final Map<String, ActivePunishment> byTargetAndType;

    public ActivePunishmentCache() {
        this.byTargetAndType = new ConcurrentHashMap<>();
    }

    public void replaceAll(Collection<ActivePunishment> punishments) {
        this.byTargetAndType.clear();

        for (ActivePunishment punishment : punishments) {
            put(punishment);
        }
    }

    public void put(ActivePunishment punishment) {
        this.byTargetAndType.put(key(punishment.targetKey(), punishment.type()), punishment);
    }

    public void remove(String targetKey, PunishmentType type) {
        this.byTargetAndType.remove(key(targetKey, type));
    }

    public Optional<ActivePunishment> active(String targetKey, PunishmentType type) {
        ActivePunishment punishment = this.byTargetAndType.get(key(targetKey, type));

        if (punishment == null) {
            return Optional.empty();
        }

        if (punishment.expired(Instant.now())) {
            remove(targetKey, type);
            return Optional.empty();
        }

        return Optional.of(punishment);
    }

    public Optional<ActivePunishment> active(UUID targetId, PunishmentType type) {
        return active("player:" + targetId, type);
    }

    public void clear() {
        this.byTargetAndType.clear();
    }

    private String key(String targetKey, PunishmentType type) {
        return targetKey + ':' + type.name();
    }
}
