package ir.naiolix.networkcore.core.cores.player.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.ProfileProgression;
import ir.naiolix.networkcore.api.player.ProfileProgressionCurve;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class PlayerActivityRepository extends MongoRepository {

    private static final String COLLECTION = "players";

    public PlayerActivityRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("nameLower"), new IndexOptions());
            collection().createIndex(Indexes.ascending("lastKnownServer"), new IndexOptions());
            collection().createIndex(Indexes.ascending("online"), new IndexOptions());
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

    public CompletableFuture<Optional<NetworkPlayerActivity>> findActivity(String input) {
        return supplyAsync(() -> findDocument(input).map(PlayerGlobalsRepository::readActivity));
    }

    public CompletableFuture<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return supplyAsync(() -> Optional.ofNullable(collection()
            .find(Filters.eq("_id", uniqueId.toString()))
            .first()).map(PlayerGlobalsRepository::readActivity));
    }

    private Optional<Document> findDocument(String input) {
        Bson filter = Filters.or(
            Filters.eq("_id", input),
            Filters.eq("nameLower", input.toLowerCase(Locale.ROOT))
        );
        return Optional.ofNullable(collection().find(filter).first());
    }

    private Document common(String name, String serverId, Instant when) {
        return new Document("name", name)
            .append("nameLower", name.toLowerCase(Locale.ROOT))
            .append("lastKnownServer", serverId)
            .append("updatedAt", when.toString());
    }

    private Document defaultProgressionFields() {
        ProfileProgression progression = new ProfileProgressionCurve().resolve(0);
        return new Document("profileXp", progression.profileXp())
            .append("profileLevel", progression.profileLevel())
            .append("profileXpIntoLevel", progression.profileXpIntoLevel())
            .append("profileXpForNextLevel", progression.profileXpForNextLevel())
            .append("apexCoins", 0)
            .append("playtimeSeconds", 0L)
            .append("chatColor", "&f");
    }
}
