package ir.naiolix.networkcore.core.cores.player.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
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
                .append("online", true)),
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
                .append("online", true)),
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
                .append("online", false)),
            new UpdateOptions().upsert(true)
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

        return new PlayerActivityRecord(uniqueId, name, server, login, logout, online);
    }

    private NetworkPlayerActivity toActivity(PlayerActivityRecord record) {
        return NetworkPlayerActivity.of(
            record.uniqueId(),
            record.name(),
            record.lastKnownServer(),
            record.lastLogin(),
            record.lastLogout(),
            record.online(),
            null,
            null
        );
    }

    private Optional<Instant> parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(Instant.parse(value));
    }
}
