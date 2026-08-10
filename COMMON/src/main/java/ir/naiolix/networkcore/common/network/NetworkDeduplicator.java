package ir.naiolix.networkcore.common.network;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class NetworkDeduplicator {

    private final ConcurrentHashMap<UUID, Long> seen;
    private final ConcurrentLinkedQueue<SeenEntry> order;
    private volatile int capacity;
    private volatile long ttlMillis;

    public NetworkDeduplicator(int capacity, Duration ttl) {
        this.seen = new ConcurrentHashMap<>();
        this.order = new ConcurrentLinkedQueue<>();
        reconfigure(capacity, ttl);
    }

    public boolean accept(UUID id) {
        long now = System.currentTimeMillis();
        purgeExpired(now, 32);
        long expiry = now + this.ttlMillis;

        while (true) {
            Long existing = this.seen.get(id);

            if (existing != null && existing > now) {
                return false;
            }

            if (existing == null) {
                if (this.seen.putIfAbsent(id, expiry) == null) {
                    recordAccepted(id, expiry);
                    return true;
                }

                continue;
            }

            if (this.seen.replace(id, existing, expiry)) {
                recordAccepted(id, expiry);
                return true;
            }
        }
    }

    public void reconfigure(int capacity, Duration ttl) {
        this.capacity = capacity;
        this.ttlMillis = Math.max(1L, ttl.toMillis());
        trimToCapacity();
    }

    public void clear() {
        this.seen.clear();
        this.order.clear();
    }

    private void recordAccepted(UUID id, long expiry) {
        this.order.offer(new SeenEntry(id, expiry));
        trimToCapacity();
    }

    private void purgeExpired(long now, int limit) {
        int checked = 0;

        while (checked < limit) {
            SeenEntry entry = this.order.peek();

            if (entry == null || entry.expiry() > now) {
                return;
            }

            this.order.poll();
            this.seen.remove(entry.id(), entry.expiry());
            checked++;
        }
    }

    private void trimToCapacity() {
        while (this.seen.size() > this.capacity) {
            SeenEntry entry = this.order.poll();

            if (entry == null) {
                return;
            }

            this.seen.remove(entry.id(), entry.expiry());
        }
    }

    private record SeenEntry(UUID id, long expiry) {
    }
}
