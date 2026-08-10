package ir.naiolix.networkcore.core.cores.travel.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.travel.model.StoredLocation;
import ir.naiolix.networkcore.core.cores.travel.model.WarpRecord;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class WarpRepository extends MongoRepository {

    private static final String COLLECTION = "travel_warps";

    public WarpRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> collection().createIndex(
            Indexes.ascending("nameKey"),
            new IndexOptions().unique(true)
        ));
    }

    public CompletableFuture<WarpRecord> save(
        String name,
        UUID creatorId,
        String creatorName,
        StoredLocation location
    ) {
        return supplyAsync(() -> {
            Instant now = Instant.now();
            String key = key(name);
            Document existing = collection().find(Filters.eq("nameKey", key)).first();
            Instant created = existing == null
                ? now
                : Instant.parse(existing.getString("createdAt"));
            WarpRecord record = new WarpRecord(
                name,
                creatorId,
                creatorName,
                location,
                created,
                now
            );
            collection().replaceOne(
                Filters.eq("nameKey", key),
                toDocument(record),
                new ReplaceOptions().upsert(true)
            );
            return record;
        });
    }

    public CompletableFuture<Optional<WarpRecord>> find(String name) {
        return supplyAsync(() -> Optional.ofNullable(collection().find(
            Filters.eq("nameKey", key(name))
        ).first()).map(this::toRecord));
    }

    public CompletableFuture<List<WarpRecord>> list() {
        return supplyAsync(() -> collection()
            .find()
            .sort(Sorts.ascending("nameKey"))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<Boolean> delete(String name) {
        return supplyAsync(() -> collection().deleteOne(
            Filters.eq("nameKey", key(name))
        ).getDeletedCount() > 0L);
    }

    private Document toDocument(WarpRecord record) {
        return new Document("name", record.name())
            .append("nameKey", key(record.name()))
            .append("creatorId", record.creatorId().toString())
            .append("creatorName", record.creatorName())
            .append("location", record.location().toDocument())
            .append("createdAt", record.createdAt().toString())
            .append("updatedAt", record.updatedAt().toString());
    }

    private WarpRecord toRecord(Document document) {
        return new WarpRecord(
            document.getString("name"),
            UUID.fromString(document.getString("creatorId")),
            document.getString("creatorName"),
            StoredLocation.fromDocument(document.get("location", Document.class)),
            Instant.parse(document.getString("createdAt")),
            Instant.parse(document.getString("updatedAt"))
        );
    }

    private String key(String name) {
        return name == null ? "warp" : name.toLowerCase(java.util.Locale.ROOT).trim();
    }
}
