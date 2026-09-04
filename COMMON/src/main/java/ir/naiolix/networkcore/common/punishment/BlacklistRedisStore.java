package ir.naiolix.networkcore.common.punishment;

import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Durable Redis punishment index shared by CORE writers and Velocity readers.
 * HASH values store expiry epoch millis, or -1 for permanent.
 */
public final class BlacklistRedisStore implements AutoCloseable {

    private final String playersKey;
    private final String ipsKey;
    private final String banPlayersKey;
    private final RedisClient client;
    private final StatefulRedisConnection<String, String> connection;

    public BlacklistRedisStore(String redisUri, String namespace) {
        Objects.requireNonNull(redisUri, "redisUri");
        Objects.requireNonNull(namespace, "namespace");
        this.playersKey = namespace + ":blacklist:players";
        this.ipsKey = namespace + ":blacklist:ips";
        this.banPlayersKey = namespace + ":ban:players";
        this.client = RedisClient.create(redisUri);
        this.connection = this.client.connect();
    }

    public void putPlayer(UUID playerId, Instant expiresAt) {
        if (playerId == null) {
            return;
        }
        sync().hset(this.playersKey, playerId.toString(), expiryValue(expiresAt));
    }

    public void removePlayer(UUID playerId) {
        if (playerId == null) {
            return;
        }
        sync().hdel(this.playersKey, playerId.toString());
    }

    public void putBanPlayer(UUID playerId, Instant expiresAt) {
        if (playerId == null) {
            return;
        }
        sync().hset(this.banPlayersKey, playerId.toString(), expiryValue(expiresAt));
    }

    public void removeBanPlayer(UUID playerId) {
        if (playerId == null) {
            return;
        }
        sync().hdel(this.banPlayersKey, playerId.toString());
    }

    public void putIpHash(String ipOrHash, Instant expiresAt) {
        if (ipOrHash == null || ipOrHash.isBlank()) {
            return;
        }
        String hash = normalizeIpKey(ipOrHash);
        sync().hset(this.ipsKey, hash, expiryValue(expiresAt));
    }

    public void removeIpHash(String ipOrHash) {
        if (ipOrHash == null || ipOrHash.isBlank()) {
            return;
        }
        sync().hdel(this.ipsKey, normalizeIpKey(ipOrHash));
    }

    public void replacePlayers(Map<UUID, Instant> players) {
        replaceHash(this.playersKey, encodePlayers(players));
    }

    public void replaceIps(Map<String, Instant> ips) {
        RedisCommands<String, String> commands = sync();
        commands.del(this.ipsKey);
        if (ips == null || ips.isEmpty()) {
            return;
        }
        Map<String, String> encoded = new HashMap<>();
        for (Map.Entry<String, Instant> entry : ips.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                continue;
            }
            encoded.put(normalizeIpKey(entry.getKey()), expiryValue(entry.getValue()));
        }
        if (!encoded.isEmpty()) {
            commands.hset(this.ipsKey, encoded);
        }
    }

    public void replaceBanPlayers(Map<UUID, Instant> players) {
        replaceHash(this.banPlayersKey, encodePlayers(players));
    }

    public Map<UUID, Long> loadPlayers() {
        return loadUuidHash(this.playersKey);
    }

    public Map<String, Long> loadIps() {
        Map<String, String> raw = sync().hgetall(this.ipsKey);
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, Long> result = new HashMap<>();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, String> entry : raw.entrySet()) {
            try {
                long expiry = Long.parseLong(entry.getValue());
                if (expiry != -1L && expiry <= now) {
                    sync().hdel(this.ipsKey, entry.getKey());
                    continue;
                }
                result.put(entry.getKey(), expiry);
            } catch (RuntimeException ignored) {
            }
        }
        return Collections.unmodifiableMap(result);
    }

    public Map<UUID, Long> loadBanPlayers() {
        return loadUuidHash(this.banPlayersKey);
    }

    public static String hashIp(String ip) {
        String normalized = ip.trim().toLowerCase(Locale.ROOT);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private Map<UUID, Long> loadUuidHash(String key) {
        Map<String, String> raw = sync().hgetall(key);
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Long> result = new HashMap<>();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, String> entry : raw.entrySet()) {
            try {
                UUID id = UUID.fromString(entry.getKey());
                long expiry = Long.parseLong(entry.getValue());
                if (expiry != -1L && expiry <= now) {
                    sync().hdel(key, entry.getKey());
                    continue;
                }
                result.put(id, expiry);
            } catch (RuntimeException ignored) {
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private void replaceHash(String key, Map<String, String> encoded) {
        RedisCommands<String, String> commands = sync();
        commands.del(key);
        if (encoded == null || encoded.isEmpty()) {
            return;
        }
        commands.hset(key, encoded);
    }

    private static Map<String, String> encodePlayers(Map<UUID, Instant> players) {
        if (players == null || players.isEmpty()) {
            return Map.of();
        }
        Map<String, String> encoded = new HashMap<>();
        for (Map.Entry<UUID, Instant> entry : players.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            encoded.put(entry.getKey().toString(), expiryValue(entry.getValue()));
        }
        return encoded;
    }

    private static String normalizeIpKey(String ipOrHash) {
        String value = ipOrHash.trim();
        if (value.startsWith("ip:")) {
            return value.substring(3);
        }
        if (value.contains(".") || value.contains(":")) {
            return hashIp(value);
        }
        return value.toLowerCase(Locale.ROOT);
    }

    private static String expiryValue(Instant expiresAt) {
        return expiresAt == null ? "-1" : Long.toString(expiresAt.toEpochMilli());
    }

    private RedisCommands<String, String> sync() {
        return this.connection.sync();
    }

    @Override
    public void close() {
        try {
            this.connection.close();
        } catch (RuntimeException ignored) {
        }
        try {
            this.client.shutdown();
        } catch (RuntimeException ignored) {
        }
    }
}
