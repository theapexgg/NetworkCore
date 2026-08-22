package ir.naiolix.networkcore.core.cores.friends.placeholder;

import ir.naiolix.networkcore.api.friends.FriendCounts;
import ir.naiolix.networkcore.api.friends.FriendsService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class FriendsPlaceholderExpansion extends PlaceholderExpansion {

    private final FriendsService friends;
    private final Map<UUID, CachedCounts> cache = new ConcurrentHashMap<>();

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
        return expansion;
    }

    public void unregisterQuietly() {
        this.unregister();
        this.cache.clear();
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
        if (existing != null && now - existing.at < TimeUnit.SECONDS.toMillis(5)) {
            return existing.counts;
        }

        try {
            FriendCounts counts = this.friends.counts(playerId).toCompletableFuture()
                .get(250, TimeUnit.MILLISECONDS);
            this.cache.put(playerId, new CachedCounts(counts, now));
            return counts;
        } catch (Exception exception) {
            return existing == null ? new FriendCounts(0, 0, 0) : existing.counts;
        }
    }

    private record CachedCounts(FriendCounts counts, long at) {
    }
}
