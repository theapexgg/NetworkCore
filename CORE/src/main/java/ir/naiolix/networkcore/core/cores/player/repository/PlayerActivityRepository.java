package ir.naiolix.networkcore.core.cores.player.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerGlobals;
import ir.naiolix.networkcore.api.player.NetworkPlayerWallet;
import ir.naiolix.networkcore.api.player.ProfileProgression;
import ir.naiolix.networkcore.api.player.ProfileProgressionCurve;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.player.model.PlayerActivityRecord;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

public final class PlayerActivityRepository extends MongoRepository {

    private static final String COLLECTION = "players";

    private final AtomicReference<ProfileProgressionCurve> curve;

    public PlayerActivityRepository(
        DatabaseManager databaseManager,
        TaskExecutor executor,
        ProfileProgressionCurve curve
    ) {
        super(databaseManager, executor, COLLECTION);
        this.curve = new AtomicReference<>(curve);
    }

    public void reconfigure(ProfileProgressionCurve next) {
        this.curve.set(next);
    }

    public ProfileProgressionCurve curve() {
        return this.curve.get();
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("nameLower"), new IndexOptions());
            collection().createIndex(Indexes.ascending("lastKnownServer"), new IndexOptions());
            collection().createIndex(Indexes.ascending("online"), new IndexOptions());
            collection().createIndex(Indexes.descending("profileXp"), new IndexOptions());
            collection().createIndex(Indexes.descending("playtimeSeconds"), new IndexOptions());
            collection().createIndex(Indexes.ascending("discordId"), new IndexOptions().sparse(true));
        });
    }

    public CompletableFuture<Void> recordOnline(
        UUID uniqueId,
        String name,
        String serverId,
        Instant when
    ) {
        return runAsync(() -> collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", common(name, serverId, when)
                .append("lastLogin", when.toString())
                .append("online", true))
                .append("$setOnInsert", defaultProgressionFields()),
            new UpdateOptions().upsert(true)
        ));
    }

    public CompletableFuture<Void> recordServerSwitch(
        UUID uniqueId,
        String name,
        String serverId,
        Instant when
    ) {
        return runAsync(() -> collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", common(name, serverId, when)
                .append("online", true))
                .append("$setOnInsert", defaultProgressionFields()),
            new UpdateOptions().upsert(true)
        ));
    }

    public CompletableFuture<Void> recordOffline(
        UUID uniqueId,
        String name,
        String serverId,
        Instant when
    ) {
        return runAsync(() -> collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", common(name, serverId, when)
                .append("lastLogout", when.toString())
                .append("online", false))
                .append("$setOnInsert", defaultProgressionFields()),
            new UpdateOptions().upsert(true)
        ));
    }

    /**
     * Hide a player from public online/last-seen surfaces (website, /seen, etc.)
     * without clearing staff presence cache. Updates lastLogout and freezes
     * lastKnownServer at the given server.
     */
    public CompletableFuture<Void> hideFromPublicPresence(
        UUID uniqueId,
        String name,
        String serverId,
        Instant when
    ) {
        return runAsync(() -> collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", common(name, serverId, when)
                .append("lastLogout", when.toString())
                .append("online", false))
                .append("$setOnInsert", defaultProgressionFields()),
            new UpdateOptions().upsert(true)
        ));
    }

    /**
     * Correct a leaked online=true while vanished (e.g. server switch race).
     * Does not move lastKnownServer so the public last-seen location stays frozen.
     */
    public CompletableFuture<Void> ensurePubliclyOffline(
        UUID uniqueId,
        String name,
        Instant when
    ) {
        return runAsync(() -> collection().updateOne(
            Filters.and(
                Filters.eq("_id", uniqueId.toString()),
                Filters.eq("online", true)
            ),
            new Document("$set", new Document("name", name)
                .append("nameLower", name.toLowerCase(Locale.ROOT))
                .append("lastLogout", when.toString())
                .append("online", false)
                .append("updatedAt", when.toString()))
        ));
    }

    public CompletableFuture<Optional<NetworkPlayerActivity>> findActivity(String input) {
        return supplyAsync(() -> findRecord(input).map(this::toActivity));
    }

    public CompletableFuture<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return supplyAsync(() -> Optional.ofNullable(collection()
            .find(Filters.eq("_id", uniqueId.toString()))
            .first()).map(this::toRecord).map(this::toActivity));
    }

    public CompletableFuture<NetworkPlayerActivity> grantProfileXp(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return supplyAsync(() -> {
            Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            int currentXp = existing == null ? 0 : readInt(existing, "profileXp", 0);
            int granted = this.curve.get().scaleGrant(currentXp, amount);
            if (granted <= 0 && amount > 0) {
                return existing == null
                    ? ensureIdentity(uniqueId, name, currentXp)
                    : toActivity(toRecord(existing));
            }
            int nextXp = currentXp + Math.max(0, granted);
            return writeProgression(uniqueId, name, existing, nextXp);
        });
    }

    public CompletableFuture<NetworkPlayerActivity> setProfileXp(
        UUID uniqueId,
        String name,
        int profileXp
    ) {
        return supplyAsync(() -> {
            Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            return writeProgression(uniqueId, name, existing, Math.max(0, profileXp));
        });
    }

    public CompletableFuture<Optional<NetworkPlayerActivity>> grantPassiveProfileXp(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return supplyAsync(() -> {
            Document existing = collection().find(Filters.eq("_id", uniqueId.toString())).first();
            int currentXp = existing == null ? 0 : readInt(existing, "profileXp", 0);
            if (!this.curve.get().shouldGrantPassive(currentXp)) {
                return Optional.empty();
            }
            int granted = this.curve.get().scaleGrant(currentXp, amount);
            if (granted <= 0) {
                return Optional.empty();
            }
            return Optional.of(writeProgression(uniqueId, name, existing, currentXp + granted));
        });
    }

    /**
     * Idempotent Apex → NetworkCore seed for presence, profileXp, and network globals.
     */
    public boolean importFromApexBlocking(Document apexDoc) {
        String id = apexDoc.getString("_id");
        if (id == null || id.isBlank()) {
            return false;
        }
        String name = apexDoc.getString("name");
        if (name == null || name.isBlank()) {
            name = id;
        }
        int apexXp = readInt(apexDoc, "profileXp", 0);
        Instant lastSeen = parseEpochMillis(apexDoc.get("lastSeenAt"))
            .or(() -> parseEpochMillis(apexDoc.get("lastJoinAt")))
            .orElse(Instant.EPOCH);
        Instant now = Instant.now();

        Document existing = collection().find(Filters.eq("_id", id)).first();
        int existingXp = existing == null ? 0 : readInt(existing, "profileXp", 0);
        int mergedXp = Math.max(existingXp, apexXp);
        ProfileProgression merged = this.curve.get().resolve(mergedXp);

        NetworkPlayerGlobals apexGlobals = PlayerGlobalsRepository.readGlobals(apexDoc);
        NetworkPlayerWallet apexWallet = PlayerGlobalsRepository.readWallet(apexDoc);
        NetworkPlayerGlobals existingGlobals = existing == null
            ? NetworkPlayerGlobals.empty()
            : PlayerGlobalsRepository.readGlobals(existing);

        int mergedCoins = Math.max(existingGlobals.apexCoins(), apexGlobals.apexCoins());
        long mergedPlaytime = Math.max(existingGlobals.playtimeSeconds(), apexGlobals.playtimeSeconds());
        int mergedJoin = Math.max(existingGlobals.joinNumber(), apexGlobals.joinNumber());

        Document set = new Document("name", name)
            .append("nameLower", name.toLowerCase(Locale.ROOT))
            .append("profileXp", merged.profileXp())
            .append("profileLevel", merged.profileLevel())
            .append("profileXpIntoLevel", merged.profileXpIntoLevel())
            .append("profileXpForNextLevel", merged.profileXpForNextLevel())
            .append("apexCoins", mergedCoins)
            .append("playtimeSeconds", mergedPlaytime)
            .append("updatedAt", now.toString());

        if (mergedJoin > 0) {
            set.append("joinNumber", mergedJoin);
        }
        if (apexGlobals.firstJoinAt() != null
            && (existingGlobals.firstJoinAt() == null
            || apexGlobals.firstJoinAt().isBefore(existingGlobals.firstJoinAt()))) {
            set.append("firstJoinAt", apexGlobals.firstJoinAt().toEpochMilli());
        } else if (existingGlobals.firstJoinAt() != null) {
            set.append("firstJoinAt", existingGlobals.firstJoinAt().toEpochMilli());
        }

        // Prefer already-linked Discord / richer cosmetics from either side
        if (existingGlobals.discordLinked() || apexGlobals.discordLinked()) {
            NetworkPlayerGlobals discordSource = existingGlobals.discordLinked()
                ? existingGlobals
                : apexGlobals;
            set.append("discordLinked", true);
            if (discordSource.discordLinkedAt() != null) {
                set.append("discordLinkedAt", discordSource.discordLinkedAt().toEpochMilli());
            }
            if (discordSource.discordId() != null) {
                set.append("discordId", discordSource.discordId());
            }
            set.append(
                "discordVerifyRewardClaimed",
                existingGlobals.discordVerifyRewardClaimed()
                    || apexGlobals.discordVerifyRewardClaimed()
            );
        }

        if (!apexGlobals.ownedTags().isEmpty() || !existingGlobals.ownedTags().isEmpty()) {
            java.util.LinkedHashSet<String> tags = new java.util.LinkedHashSet<>();
            tags.addAll(existingGlobals.ownedTags());
            tags.addAll(apexGlobals.ownedTags());
            set.append("ownedTags", new java.util.ArrayList<>(tags));
        }
        String activeTag = existingGlobals.activeTag() != null
            ? existingGlobals.activeTag()
            : apexGlobals.activeTag();
        if (activeTag != null) {
            set.append("activeTag", activeTag);
        }
        String nickname = existingGlobals.nickname() != null
            ? existingGlobals.nickname()
            : apexGlobals.nickname();
        if (nickname != null) {
            set.append("nickname", nickname);
        }
        String chatColor = existingGlobals.chatColor() != null
            && !existingGlobals.chatColor().equals("&f")
            ? existingGlobals.chatColor()
            : apexGlobals.chatColor();
        set.append("chatColor", chatColor == null ? "&f" : chatColor);

        if (!apexGlobals.claimedPlaytime().isEmpty() || !existingGlobals.claimedPlaytime().isEmpty()) {
            java.util.LinkedHashSet<String> claimed = new java.util.LinkedHashSet<>();
            claimed.addAll(existingGlobals.claimedPlaytime());
            claimed.addAll(apexGlobals.claimedPlaytime());
            set.append("claimedPlaytime", new java.util.ArrayList<>(claimed));
        }
        set.append("dailyStreak", Math.max(existingGlobals.dailyStreak(), apexGlobals.dailyStreak()));
        set.append(
            "lastDailyClaim",
            Math.max(existingGlobals.lastDailyClaim(), apexGlobals.lastDailyClaim())
        );

        // Ledger arrays: keep existing if present, otherwise take Apex
        NetworkPlayerWallet existingWallet = existing == null
            ? NetworkPlayerWallet.empty()
            : PlayerGlobalsRepository.readWallet(existing);
        if (existingWallet.awardedBalances().isEmpty() && !apexWallet.awardedBalances().isEmpty()) {
            set.append("awardedBalances", apexDoc.get("awardedBalances"));
        }
        if (existingWallet.tebexGiftCards().isEmpty() && !apexWallet.tebexGiftCards().isEmpty()) {
            set.append("tebexGiftCards", apexDoc.get("tebexGiftCards"));
        }

        if (existing == null) {
            set.append("online", false)
                .append("lastKnownServer", "imported")
                .append("lastLogout", lastSeen.toString())
                .append("lastLogin", lastSeen.toString());
        }

        collection().updateOne(
            Filters.eq("_id", id),
            new Document("$set", set),
            new UpdateOptions().upsert(true)
        );
        return true;
    }

    public CompletableFuture<Boolean> importFromApex(Document apexDoc) {
        return supplyAsync(() -> importFromApexBlocking(apexDoc));
    }

    private NetworkPlayerActivity writeProgression(
        UUID uniqueId,
        String name,
        Document existing,
        int profileXp
    ) {
        ProfileProgression progression = this.curve.get().resolve(profileXp);
        Instant now = Instant.now();
        String safeName = name == null || name.isBlank()
            ? (existing != null && existing.getString("name") != null
                ? existing.getString("name")
                : uniqueId.toString())
            : name;
        String server = existing != null && existing.getString("lastKnownServer") != null
            ? existing.getString("lastKnownServer")
            : "unknown";
        boolean online = existing != null && Boolean.TRUE.equals(existing.getBoolean("online"));

        Document set = common(safeName, server, now)
            .append("profileXp", progression.profileXp())
            .append("profileLevel", progression.profileLevel())
            .append("profileXpIntoLevel", progression.profileXpIntoLevel())
            .append("profileXpForNextLevel", progression.profileXpForNextLevel())
            .append("online", online);

        Document setOnInsert = new Document("lastLogin", now.toString())
            .append("lastLogout", now.toString());

        collection().updateOne(
            Filters.eq("_id", uniqueId.toString()),
            new Document("$set", set).append("$setOnInsert", setOnInsert),
            new UpdateOptions().upsert(true)
        );

        Instant login = existing == null
            ? now
            : parseInstant(existing.getString("lastLogin")).orElse(now);
        Instant logout = existing == null
            ? null
            : parseInstant(existing.getString("lastLogout")).orElse(null);

        return NetworkPlayerActivity.of(
            uniqueId,
            safeName,
            server,
            login,
            logout,
            online,
            progression,
            existing == null
                ? NetworkPlayerGlobals.empty()
                : PlayerGlobalsRepository.readGlobals(existing)
        );
    }

    private NetworkPlayerActivity ensureIdentity(UUID uniqueId, String name, int profileXp) {
        return writeProgression(uniqueId, name, null, profileXp);
    }

    private Document defaultProgressionFields() {
        ProfileProgression progression = this.curve.get().resolve(0);
        return new Document("profileXp", progression.profileXp())
            .append("profileLevel", progression.profileLevel())
            .append("profileXpIntoLevel", progression.profileXpIntoLevel())
            .append("profileXpForNextLevel", progression.profileXpForNextLevel())
            .append("apexCoins", 0)
            .append("playtimeSeconds", 0L)
            .append("chatColor", "&f");
    }

    private Optional<PlayerActivityRecord> findRecord(String input) {
        Bson filter = Filters.or(
            Filters.eq("_id", input),
            Filters.eq("nameLower", input.toLowerCase(Locale.ROOT))
        );
        Document document = collection().find(filter).first();
        return Optional.ofNullable(document).map(this::toRecord);
    }

    private Document common(String name, String serverId, Instant when) {
        return new Document("name", name)
            .append("nameLower", name.toLowerCase(Locale.ROOT))
            .append("lastKnownServer", serverId)
            .append("updatedAt", when.toString());
    }

    private PlayerActivityRecord toRecord(Document document) {
        UUID uniqueId = UUID.fromString(document.getString("_id"));
        String name = document.getString("name");
        String server = document.getString("lastKnownServer");
        Instant login = parseInstant(document.getString("lastLogin")).orElse(null);
        Instant logout = parseInstant(document.getString("lastLogout")).orElse(null);
        boolean online = Boolean.TRUE.equals(document.getBoolean("online"));
        int profileXp = readInt(document, "profileXp", 0);
        ProfileProgression progression = this.curve.get().resolve(profileXp);
        int storedLevel = readInt(document, "profileLevel", progression.profileLevel());
        int into = readInt(document, "profileXpIntoLevel", progression.profileXpIntoLevel());
        int next = readInt(document, "profileXpForNextLevel", progression.profileXpForNextLevel());

        return new PlayerActivityRecord(
            uniqueId,
            name,
            server == null ? "unknown" : server,
            login,
            logout,
            online,
            profileXp,
            storedLevel > 0 ? storedLevel : progression.profileLevel(),
            into,
            next > 0 ? next : progression.profileXpForNextLevel(),
            PlayerGlobalsRepository.readGlobals(document)
        );
    }

    private NetworkPlayerActivity toActivity(PlayerActivityRecord record) {
        return new NetworkPlayerActivity(
            record.uniqueId(),
            record.name(),
            record.lastKnownServer(),
            record.lastLogin(),
            record.lastLogout(),
            record.online(),
            record.profileXp(),
            record.profileLevel(),
            record.profileXpIntoLevel(),
            record.profileXpForNextLevel(),
            record.globals()
        );
    }

    private int readInt(Document document, String key, int fallback) {
        Object raw = document.get(key);
        if (raw instanceof Number number) {
            return Math.max(0, number.intValue());
        }
        return fallback;
    }

    private Optional<Instant> parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(Instant.parse(value));
    }

    private Optional<Instant> parseEpochMillis(Object raw) {
        if (!(raw instanceof Number number)) {
            return Optional.empty();
        }
        long millis = number.longValue();
        if (millis <= 0L) {
            return Optional.empty();
        }
        return Optional.of(Instant.ofEpochMilli(millis));
    }
}
