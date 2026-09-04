package ir.naiolix.networkcore.core.cores.punishment.cache;

import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ActivePunishmentCache {

    private volatile Map<String, ActivePunishment> byTargetAndType;

    public ActivePunishmentCache() {
        this.byTargetAndType = new ConcurrentHashMap<>();
    }

    public void replaceAll(Collection<ActivePunishment> punishments) {
        Map<String, ActivePunishment> next = new ConcurrentHashMap<>();
        if (punishments != null) {
            for (ActivePunishment punishment : punishments) {
                next.put(key(punishment.targetKey(), punishment.type()), punishment);
            }
        }
        this.byTargetAndType = next;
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

    public List<ActivePunishment> list(PunishmentType filter) {
        Instant now = Instant.now();
        List<ActivePunishment> out = new ArrayList<>();
        for (ActivePunishment punishment : this.byTargetAndType.values()) {
            if (punishment.expired(now)) {
                continue;
            }
            if (punishment.type() != PunishmentType.BAN
                && punishment.type() != PunishmentType.MUTE
                && punishment.type() != PunishmentType.BLACKLIST) {
                continue;
            }
            if (filter != null && punishment.type() != filter) {
                continue;
            }
            out.add(punishment);
        }
        out.sort(Comparator.comparing(ActivePunishment::createdAt).reversed());
        return out;
    }

    public void clear() {
        this.byTargetAndType = new ConcurrentHashMap<>();
    }

    private String key(String targetKey, PunishmentType type) {
        return targetKey + ':' + type.name();
    }
}
