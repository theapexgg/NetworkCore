package ir.naiolix.networkcore.core.cores.utility.visibility.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityState;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class VisibilityRepository extends MongoRepository {

    private static final String COLLECTION = "visibility_states";

    public VisibilityRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("playerNameLower"), new IndexOptions());
            collection().createIndex(Indexes.ascending("disguiseNameLower"), new IndexOptions());
            collection().createIndex(Indexes.ascending("disguiseRankLower"), new IndexOptions());
        });
    }

    public CompletableFuture<Optional<VisibilityState>> load(UUID playerId) {
        return supplyAsync(() -> Optional.ofNullable(collection()
            .find(Filters.eq("_id", playerId.toString()))
            .first())
            .map(this::read));
    }

    public CompletableFuture<Void> save(VisibilityState state) {
        return runAsync(() -> collection().replaceOne(
            Filters.eq("_id", state.playerId().toString()),
            write(state),
            new ReplaceOptions().upsert(true)
        ));
    }

    public CompletableFuture<Void> delete(UUID playerId) {
        return runAsync(() -> collection().deleteOne(Filters.eq("_id", playerId.toString())));
    }

    private Document write(VisibilityState state) {
        String disguise = state.disguiseName();
        String rank = state.rank();
        return new Document("_id", state.playerId().toString())
            .append("playerId", state.playerId().toString())
            .append("playerName", state.playerName())
            .append("playerNameLower", lower(state.playerName()))
            .append("serverId", state.serverId())
            .append("vanished", state.vanished())
            .append("disguised", state.disguised())
            .append("disguiseName", disguise)
            .append("disguiseNameLower", lower(disguise))
            .append("disguiseRank", rank)
            .append("disguiseRankLower", lower(rank))
            .append("disguisePrefix", state.prefix())
            .append("disguiseSuffix", state.suffix())
            .append("updatedAt", state.updatedAt().toString());
    }

    private VisibilityState read(Document document) {
        return new VisibilityState(
            UUID.fromString(document.getString("playerId")),
            document.getString("playerName"),
            document.getString("serverId"),
            document.getBoolean("vanished", false),
            document.getBoolean("disguised", false),
            document.getString("disguiseName"),
            string(document, "disguiseRank", "default"),
            string(document, "disguisePrefix", ""),
            string(document, "disguiseSuffix", ""),
            instant(document.getString("updatedAt"))
        );
    }

    private String string(Document document, String key, String fallback) {
        String value = document.getString(key);
        return value == null ? fallback : value;
    }

    private Instant instant(String value) {
        if (value == null || value.isBlank()) {
            return Instant.now();
        }

        try {
            return Instant.parse(value);
        } catch (RuntimeException exception) {
            return Instant.now();
        }
    }

    private String lower(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
