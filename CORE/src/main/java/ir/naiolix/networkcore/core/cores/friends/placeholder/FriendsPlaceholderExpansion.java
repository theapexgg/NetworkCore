package ir.naiolix.networkcore.core.cores.friends.placeholder;

import ir.naiolix.networkcore.api.friends.FriendCounts;
import ir.naiolix.networkcore.api.friends.FriendsService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Friends PAPI. Never blocks the server thread on Mongo.
 * Returns stale/zero counts immediately and refreshes in the background.
 */
public final class FriendsPlaceholderExpansion extends PlaceholderExpansion implements Listener {

    private static final long FRESH_MS = TimeUnit.SECONDS.toMillis(30);
    private static final int MAX_CACHE = 512;
    private static final FriendCounts EMPTY = new FriendCounts(0, 0, 0);

    private final FriendsService friends;
    private final Map<UUID, CachedCounts> cache = new ConcurrentHashMap<>();
    private final Set<UUID> refreshing = ConcurrentHashMap.newKeySet();
    private Plugin plugin;

    private FriendsPlaceholderExpansion(FriendsService friends) {
        this.friends = friends;
    }

    public static FriendsPlaceholderExpansion register(FriendsService friends) {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return null;
        }

        FriendsPlaceholderExpansion expansion = new FriendsPlaceholderExpansion(friends);
        if (!expansion.register()) {
            return null;
        }

        Plugin host = Bukkit.getPluginManager().getPlugin("NetworkCore");
        if (host != null) {
            expansion.plugin = host;
            Bukkit.getPluginManager().registerEvents(expansion, host);
        }
        return expansion;
    }

    public void unregisterQuietly() {
        HandlerList.unregisterAll(this);
        this.unregister();
        this.cache.clear();
        this.refreshing.clear();
    }

    public void invalidate(UUID playerId) {
        if (playerId == null) {
            return;
        }
        this.cache.remove(playerId);
        this.refreshing.remove(playerId);
    }

    public void invalidate(UUID first, UUID second) {
        invalidate(first);
        invalidate(second);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        invalidate(event.getPlayer().getUniqueId());
    }

    @Override
    public @NotNull String getIdentifier() {
        return "friends";
    }

    @Override
    public @NotNull String getAuthor() {
        return "NetworkCore";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        FriendCounts counts = cached(player.getUniqueId());
        return switch (params.toLowerCase(Locale.ROOT).trim()) {
            case "online", "friends_online" -> String.valueOf(counts.online());
            case "total", "count", "friends_total", "friends_count" -> String.valueOf(counts.total());
            case "pending", "friends_pending" -> String.valueOf(counts.pending());
            default -> null;
        };
    }

    private FriendCounts cached(UUID playerId) {
        long now = System.currentTimeMillis();
        CachedCounts existing = this.cache.get(playerId);
        if (existing != null && now - existing.at < FRESH_MS) {
            return existing.counts;
        }

        // Never .get() on the main thread — TAB/scoreboard polls this every tick-ish.
        refreshAsync(playerId);
        return existing == null ? EMPTY : existing.counts;
    }

    private void refreshAsync(UUID playerId) {
        if (!this.refreshing.add(playerId)) {
            return;
        }

        this.friends.counts(playerId).whenComplete((counts, throwable) -> {
            this.refreshing.remove(playerId);
            if (counts == null || throwable != null) {
                return;
            }
            this.cache.put(playerId, new CachedCounts(counts, System.currentTimeMillis()));
            sweep();
        });
    }

    private void sweep() {
        if (this.cache.size() <= MAX_CACHE) {
            return;
        }

        long cutoff = System.currentTimeMillis() - FRESH_MS;
        Iterator<Map.Entry<UUID, CachedCounts>> iterator = this.cache.entrySet().iterator();
        while (iterator.hasNext() && this.cache.size() > MAX_CACHE / 2) {
            Map.Entry<UUID, CachedCounts> entry = iterator.next();
            if (entry.getValue().at < cutoff) {
                iterator.remove();
            }
        }

        while (this.cache.size() > MAX_CACHE) {
            UUID first = this.cache.keySet().iterator().next();
            this.cache.remove(first);
        }
    }

    private record CachedCounts(FriendCounts counts, long at) {
    }
}
