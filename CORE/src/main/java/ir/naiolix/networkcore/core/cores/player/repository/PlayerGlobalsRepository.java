package ir.naiolix.networkcore.core.cores.player.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import ir.naiolix.networkcore.api.player.NetworkAwardedBalance;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerGlobals;
import ir.naiolix.networkcore.api.player.NetworkPlayerWallet;
import ir.naiolix.networkcore.api.player.NetworkTebexGiftCard;
import ir.naiolix.networkcore.api.player.ProfileProgression;
import ir.naiolix.networkcore.api.player.ProfileProgressionCurve;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Network-owned permanent globals on the shared {@code players} collection.
 */
public final class PlayerGlobalsRepository extends MongoRepository {

    private static final String COLLECTION = "players";
    private static final String META_COLLECTION = "server_meta";
    private static final String COUNTERS_ID = "counters";

    private final DatabaseManager databaseManager;

    public PlayerGlobalsRepository(
        DatabaseManager databaseManager,
        TaskExecutor executor,
        ProfileProgressionCurve ignored
    ) {
        super(databaseManager, executor, COLLECTION);
        this.databaseManager = databaseManager;
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("discordId"), new IndexOptions().sparse(true));
            collection().createIndex(Indexes.descending("apexCoins"), new IndexOptions());
            collection().createIndex(Indexes.descending("playtimeSeconds"), new IndexOptions());
            collection().createIndex(Indexes.ascending("joinNumber"), new IndexOptions());
        });
    }

    public CompletableFuture<NetworkPlayerWallet> findWallet(UUID uniqueId) {
        return supplyAsync(() -> {
            Document doc = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            return doc == null ? NetworkPlayerWallet.empty() : readWallet(doc);
        });
    }

    public CompletableFuture<NetworkPlayerWallet> setApexCoins(UUID uniqueId, String name, int amount) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.set("apexCoins", Math.max(0, amount)),
                new UpdateOptions().upsert(true)
            );
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<NetworkPlayerWallet> grantApexCoins(UUID uniqueId, String name, int amount) {
        return supplyAsync(() -> {
            if (amount == 0) {
                Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
                return existing == null ? NetworkPlayerWallet.empty() : readWallet(existing);
            }
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.inc("apexCoins", amount),
                new UpdateOptions().upsert(true)
            );
            Document doc = require(uniqueId);
            int coins = readInt(doc, "apexCoins", 0);
            if (coins < 0) {
                collection().updateOne(Filters.eq("_id", uniqueId.toString()), Updates.set("apexCoins", 0));
            }
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<NetworkPlayerWallet> addAwardedBalance(
        UUID uniqueId,
        String name,
        NetworkAwardedBalance entry
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            Document row = new Document("label", entry.label())
                .append("usdValue", entry.usdValue())
                .append("grantedAt", entry.grantedAt())
                .append("source", entry.source());
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.push("awardedBalances", row),
                new UpdateOptions().upsert(true)
            );
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<NetworkPlayerWallet> addTebexGiftCard(
        UUID uniqueId,
        String name,
        NetworkTebexGiftCard card
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            Document row = cardDocument(card);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.push("tebexGiftCards", row),
                new UpdateOptions().upsert(true)
            );
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<NetworkPlayerWallet> voidTebexGiftCard(UUID uniqueId, int cardId) {
        return supplyAsync(() -> {
            Document doc = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            if (doc == null) {
                return NetworkPlayerWallet.empty();
            }
            List<Document> cards = readDocumentList(doc, "tebexGiftCards");
            boolean changed = false;
            for (Document card : cards) {
                if (readInt(card, "id", -1) == cardId) {
                    card.put("voided", true);
                    changed = true;
                }
            }
            if (changed) {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.set("tebexGiftCards", cards)
                );
            }
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<NetworkPlayerWallet> updateTebexGiftCard(
        UUID uniqueId,
        int cardId,
        double remaining,
        boolean voided
    ) {
        return supplyAsync(() -> {
            Document doc = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            if (doc == null) {
                return NetworkPlayerWallet.empty();
            }
            List<Document> cards = readDocumentList(doc, "tebexGiftCards");
            boolean changed = false;
            for (Document card : cards) {
                if (readInt(card, "id", -1) == cardId) {
                    card.put("remaining", Math.max(0D, remaining));
                    card.put("voided", voided);
                    changed = true;
                }
            }
            if (changed) {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.set("tebexGiftCards", cards)
                );
            }
            return readWallet(require(uniqueId));
        });
    }

    public CompletableFuture<Integer> allocateFirstJoinNumber() {
        return supplyAsync(() -> {
            Document updated = this.databaseManager.collection(META_COLLECTION).findOneAndUpdate(
                Filters.eq("_id", COUNTERS_ID),
                Updates.inc("firstJoinCounter", 1),
                new FindOneAndUpdateOptions()
                    .upsert(true)
                    .returnDocument(ReturnDocument.AFTER)
            );
            if (updated == null) {
                return -1;
            }
            Object value = updated.get("firstJoinCounter");
            return value instanceof Number number ? number.intValue() : -1;
        });
    }

    public CompletableFuture<NetworkPlayerActivity> ensureFirstJoin(
        UUID uniqueId,
        String name,
        Instant firstJoinAt,
        int joinNumber,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            Document set = identitySet(uniqueId, name);
            if (existing == null || existing.get("firstJoinAt") == null) {
                if (firstJoinAt != null) {
                    set.append("firstJoinAt", firstJoinAt.toEpochMilli());
                }
            }
            if (joinNumber > 0 && (existing == null || readInt(existing, "joinNumber", 0) <= 0)) {
                set.append("joinNumber", joinNumber);
            }
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                new Document("$set", set).append("$setOnInsert", defaultInsert(progressionCurve)),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> addPlaytimeSeconds(
        UUID uniqueId,
        String name,
        long seconds,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            if (seconds <= 0L) {
                Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
                return existing == null
                    ? emptyActivity(uniqueId, name, progressionCurve)
                    : readActivity(existing, progressionCurve);
            }
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.inc("playtimeSeconds", seconds),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> markPlaytimeClaimed(
        UUID uniqueId,
        String name,
        String claimId,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.addToSet("claimedPlaytime", claimId),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setDailyStreak(
        UUID uniqueId,
        String name,
        int streak,
        long lastDailyClaimMs,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.combine(
                    Updates.set("dailyStreak", Math.max(0, streak)),
                    Updates.set("lastDailyClaim", Math.max(0L, lastDailyClaimMs))
                ),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> linkDiscord(
        UUID uniqueId,
        String name,
        String discordId,
        Instant linkedAt,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            Instant at = linkedAt == null ? Instant.now() : linkedAt;
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.combine(
                    Updates.set("discordLinked", true),
                    Updates.set("discordLinkedAt", at.toEpochMilli()),
                    Updates.set("discordId", discordId)
                ),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> unlinkDiscord(
        UUID uniqueId,
        String name,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.combine(
                    Updates.set("discordLinked", false),
                    Updates.unset("discordLinkedAt"),
                    Updates.unset("discordId")
                ),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setDiscordVerifyRewardClaimed(
        UUID uniqueId,
        String name,
        boolean claimed,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.set("discordVerifyRewardClaimed", claimed),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<java.util.Optional<NetworkPlayerActivity>> findByDiscordId(
        String discordId,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            if (discordId == null || discordId.isBlank()) {
                return java.util.Optional.empty();
            }
            Document doc = collection().find(Filters.eq("discordId", discordId)).first();
            return java.util.Optional.ofNullable(doc).map(value -> readActivity(value, progressionCurve));
        });
    }

    public CompletableFuture<NetworkPlayerActivity> grantOwnedTag(
        UUID uniqueId,
        String name,
        String tagId,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.addToSet("ownedTags", tagId),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setActiveTag(
        UUID uniqueId,
        String name,
        String tagId,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            if (tagId == null || tagId.isBlank()) {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.unset("activeTag"),
                    new UpdateOptions().upsert(true)
                );
            } else {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.set("activeTag", tagId),
                    new UpdateOptions().upsert(true)
                );
            }
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setNickname(
        UUID uniqueId,
        String name,
        String nickname,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            if (nickname == null || nickname.isBlank()) {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.unset("nickname"),
                    new UpdateOptions().upsert(true)
                );
            } else {
                collection().updateOne(
                    Filters.eq("_id", uniqueId.toString()),
                    Updates.set("nickname", nickname),
                    new UpdateOptions().upsert(true)
                );
            }
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setChatColor(
        UUID uniqueId,
        String name,
        String chatColor,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            touchIdentity(uniqueId, name);
            String color = chatColor == null || chatColor.isBlank() ? "&f" : chatColor;
            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                Updates.set("chatColor", color),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> upsertGlobals(
        UUID uniqueId,
        String name,
        NetworkPlayerGlobals globals,
        NetworkPlayerWallet wallet,
        ProfileProgressionCurve progressionCurve
    ) {
        return supplyAsync(() -> {
            NetworkPlayerGlobals safeGlobals = globals == null
                ? NetworkPlayerGlobals.empty()
                : globals;
            NetworkPlayerWallet safeWallet = wallet == null
                ? NetworkPlayerWallet.empty()
                : wallet;
            Document set = identitySet(uniqueId, name)
                .append("apexCoins", Math.max(safeGlobals.apexCoins(), safeWallet.apexCoins()))
                .append("playtimeSeconds", safeGlobals.playtimeSeconds())
                .append("claimedPlaytime", safeGlobals.claimedPlaytime())
                .append("dailyStreak", safeGlobals.dailyStreak())
                .append("lastDailyClaim", safeGlobals.lastDailyClaim())
                .append("discordLinked", safeGlobals.discordLinked())
                .append("discordVerifyRewardClaimed", safeGlobals.discordVerifyRewardClaimed())
                .append("ownedTags", safeGlobals.ownedTags())
                .append("chatColor", safeGlobals.chatColor())
                .append("awardedBalances", awardedDocuments(safeWallet.awardedBalances()))
                .append("tebexGiftCards", cardDocuments(safeWallet.tebexGiftCards()));

            if (safeGlobals.firstJoinAt() != null) {
                set.append("firstJoinAt", safeGlobals.firstJoinAt().toEpochMilli());
            }
            if (safeGlobals.joinNumber() > 0) {
                set.append("joinNumber", safeGlobals.joinNumber());
            }
            if (safeGlobals.discordLinkedAt() != null) {
                set.append("discordLinkedAt", safeGlobals.discordLinkedAt().toEpochMilli());
            }
            if (safeGlobals.discordId() != null) {
                set.append("discordId", safeGlobals.discordId());
            }
            if (safeGlobals.activeTag() != null) {
                set.append("activeTag", safeGlobals.activeTag());
            }
            if (safeGlobals.nickname() != null) {
                set.append("nickname", safeGlobals.nickname());
            }

            collection().updateOne(
                Filters.eq("_id", uniqueId.toString()),
                new Document("$set", set).append("$setOnInsert", defaultInsert(progressionCurve)),
                new UpdateOptions().upsert(true)
            );
            return readActivity(require(uniqueId), progressionCurve);
        });
    }

    public static NetworkPlayerActivity readActivity(Document document) {
        return readActivity(document, new ProfileProgressionCurve());
    }

    public static NetworkPlayerActivity readActivity(
        Document document,
        ProfileProgressionCurve progressionCurve
    ) {
        UUID uniqueId = UUID.fromString(document.getString("_id"));
        String name = document.getString("name");
        String server = document.getString("lastKnownServer");
        Instant login = parseInstant(document.getString("lastLogin")).orElse(null);
        Instant logout = parseInstant(document.getString("lastLogout")).orElse(null);
        boolean online = Boolean.TRUE.equals(document.getBoolean("online"));
        int profileXp = readInt(document, "profileXp", 0);
        ProfileProgressionCurve curve = progressionCurve == null
            ? new ProfileProgressionCurve()
            : progressionCurve;
        ProfileProgression progression = curve.resolve(profileXp);
        return NetworkPlayerActivity.of(
            uniqueId,
            name == null || name.isBlank() ? uniqueId.toString() : name,
            server == null ? "unknown" : server,
            login,
            logout,
            online,
            progression,
            readGlobals(document)
        );
    }

    public static NetworkPlayerGlobals readGlobals(Document document) {
        Instant firstJoin = parseEpoch(document.get("firstJoinAt")).orElse(null);
        Instant discordLinkedAt = parseEpoch(document.get("discordLinkedAt")).orElse(null);
        return new NetworkPlayerGlobals(
            readInt(document, "apexCoins", 0),
            firstJoin,
            readInt(document, "joinNumber", 0),
            readLong(document, "playtimeSeconds", 0L),
            readStringList(document, "claimedPlaytime"),
            readInt(document, "dailyStreak", 0),
            readLong(document, "lastDailyClaim", 0L),
            Boolean.TRUE.equals(document.getBoolean("discordLinked")),
            discordLinkedAt,
            document.getString("discordId"),
            Boolean.TRUE.equals(document.getBoolean("discordVerifyRewardClaimed")),
            readStringList(document, "ownedTags"),
            document.getString("activeTag"),
            document.getString("nickname"),
            document.getString("chatColor") == null ? "&f" : document.getString("chatColor")
        );
    }

    public static NetworkPlayerWallet readWallet(Document document) {
        return new NetworkPlayerWallet(
            readInt(document, "apexCoins", 0),
            readAwards(document),
            readCards(document)
        );
    }

    private void touchIdentity(UUID uniqueId, String name) {
        Instant now = Instant.now();
        String safeName = name == null || name.isBlank() ? uniqueId.toString() : name;
        collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", new Document("name", safeName)
                .append("nameLower", safeName.toLowerCase(Locale.ROOT))
                .append("updatedAt", now.toString()))
                .append("$setOnInsert", new Document("online", false)
                    .append("lastKnownServer", "unknown")
                    .append("lastLogin", now.toString())
                    .append("lastLogout", now.toString())
                    .append("profileXp", 0)
                    .append("profileLevel", 1)
                    .append("profileXpIntoLevel", 0)
                    .append("profileXpForNextLevel", 1)
                    .append("apexCoins", 0)
                    .append("playtimeSeconds", 0L)
                    .append("chatColor", "&f")),
            new UpdateOptions().upsert(true)
        );
    }

    private Document identitySet(UUID uniqueId, String name) {
        String safeName = name == null || name.isBlank() ? uniqueId.toString() : name;
        return new Document("name", safeName)
            .append("nameLower", safeName.toLowerCase(Locale.ROOT))
            .append("updatedAt", Instant.now().toString());
    }

    private Document defaultInsert(ProfileProgressionCurve progressionCurve) {
        ProfileProgression progression = progressionCurve.resolve(0);
        Instant now = Instant.now();
        return new Document("online", false)
            .append("lastKnownServer", "unknown")
            .append("lastLogin", now.toString())
            .append("lastLogout", now.toString())
            .append("profileXp", progression.profileXp())
            .append("profileLevel", progression.profileLevel())
            .append("profileXpIntoLevel", progression.profileXpIntoLevel())
            .append("profileXpForNextLevel", progression.profileXpForNextLevel())
            .append("apexCoins", 0)
            .append("playtimeSeconds", 0L)
            .append("chatColor", "&f");
    }

    private Document require(UUID uniqueId) {
        Document doc = collection().find(Filters.eq("_id", uniqueId.toString())).first();
        if (doc == null) {
            throw new IllegalStateException("Missing player doc for " + uniqueId);
        }
        return doc;
    }

    private NetworkPlayerActivity emptyActivity(
        UUID uniqueId,
        String name,
        ProfileProgressionCurve progressionCurve
    ) {
        ProfileProgression progression = progressionCurve.resolve(0);
        return NetworkPlayerActivity.of(
            uniqueId,
            name == null || name.isBlank() ? uniqueId.toString() : name,
            "unknown",
            null,
            null,
            false,
            progression,
            NetworkPlayerGlobals.empty()
        );
    }

    private static List<Document> awardedDocuments(List<NetworkAwardedBalance> entries) {
        List<Document> docs = new ArrayList<>();
        for (NetworkAwardedBalance entry : entries) {
            docs.add(new Document("label", entry.label())
                .append("usdValue", entry.usdValue())
                .append("grantedAt", entry.grantedAt())
                .append("source", entry.source()));
        }
        return docs;
    }

    private static List<Document> cardDocuments(List<NetworkTebexGiftCard> cards) {
        List<Document> docs = new ArrayList<>();
        for (NetworkTebexGiftCard card : cards) {
            docs.add(cardDocument(card));
        }
        return docs;
    }

    private static Document cardDocument(NetworkTebexGiftCard card) {
        return new Document("id", card.id())
            .append("code", card.code())
            .append("amount", card.amount())
            .append("remaining", card.remaining())
            .append("currency", card.currency())
            .append("note", card.note())
            .append("createdAt", card.createdAt())
            .append("createdBy", card.createdBy())
            .append("voided", card.voided());
    }

    private static List<NetworkAwardedBalance> readAwards(Document document) {
        List<NetworkAwardedBalance> awards = new ArrayList<>();
        for (Document row : readDocumentList(document, "awardedBalances")) {
            String label = row.getString("label");
            if (label == null || label.isBlank()) {
                continue;
            }
            awards.add(new NetworkAwardedBalance(
                label,
                readDouble(row, "usdValue", 0D),
                readLong(row, "grantedAt", 0L),
                row.getString("source") == null ? "" : row.getString("source")
            ));
        }
        return awards;
    }

    private static List<NetworkTebexGiftCard> readCards(Document document) {
        List<NetworkTebexGiftCard> cards = new ArrayList<>();
        for (Document row : readDocumentList(document, "tebexGiftCards")) {
            String code = row.getString("code");
            if (code == null || code.isBlank()) {
                continue;
            }
            cards.add(new NetworkTebexGiftCard(
                readInt(row, "id", 0),
                code,
                readDouble(row, "amount", 0D),
                readDouble(row, "remaining", 0D),
                row.getString("currency"),
                row.getString("note"),
                readLong(row, "createdAt", 0L),
                row.getString("createdBy"),
                Boolean.TRUE.equals(row.getBoolean("voided"))
            ));
        }
        return cards;
    }

    private static List<Document> readDocumentList(Document document, String key) {
        Object raw = document.get(key);
        List<Document> out = new ArrayList<>();
        if (!(raw instanceof List<?> list)) {
            return out;
        }
        for (Object entry : list) {
            if (entry instanceof Document doc) {
                out.add(doc);
            }
        }
        return out;
    }

    private static List<String> readStringList(Document document, String key) {
        Object raw = document.get(key);
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (Object entry : list) {
            if (entry != null) {
                String value = entry.toString();
                if (!value.isBlank()) {
                    out.add(value);
                }
            }
        }
        return out;
    }

    private static int readInt(Document document, String key, int fallback) {
        Object raw = document.get(key);
        if (raw instanceof Number number) {
            return Math.max(0, number.intValue());
        }
        return fallback;
    }

    private static long readLong(Document document, String key, long fallback) {
        Object raw = document.get(key);
        if (raw instanceof Number number) {
            return Math.max(0L, number.longValue());
        }
        return fallback;
    }

    private static double readDouble(Document document, String key, double fallback) {
        Object raw = document.get(key);
        if (raw instanceof Number number) {
            return number.doubleValue();
        }
        return fallback;
    }

    private static java.util.Optional<Instant> parseEpoch(Object raw) {
        if (!(raw instanceof Number number)) {
            return java.util.Optional.empty();
        }
        long millis = number.longValue();
        if (millis <= 0L) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(Instant.ofEpochMilli(millis));
    }

    private static java.util.Optional<Instant> parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(Instant.parse(value));
    }
}
