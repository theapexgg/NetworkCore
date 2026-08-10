package ir.naiolix.networkcore.core.cores.travel.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.travel.model.HomeRecord;
import ir.naiolix.networkcore.core.cores.travel.model.StoredLocation;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class HomeRepository extends MongoRepository {

    private static final String COLLECTION = "travel_homes";

    public HomeRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(
                Indexes.compoundIndex(Indexes.ascending("ownerId"), Indexes.ascending("nameKey")),
                new IndexOptions().unique(true)
            );
            collection().createIndex(Indexes.ascending("ownerId"), new IndexOptions());
        });
    }

    public CompletableFuture<HomeRecord> save(
        UUID ownerId,
        String ownerName,
        String name,
        StoredLocation location
    ) {
        return supplyAsync(() -> {
            Instant now = Instant.now();
            String key = key(name);
            Document existing = collection().find(Filters.and(
                Filters.eq("ownerId", ownerId.toString()),
                Filters.eq("nameKey", key)
            )).first();
            Instant created = existing == null
                ? now
                : Instant.parse(existing.getString("createdAt"));
            HomeRecord record = new HomeRecord(ownerId, ownerName, name, location, created, now);
            collection().replaceOne(
                Filters.and(Filters.eq("ownerId", ownerId.toString()), Filters.eq("nameKey", key)),
                toDocument(record),
                new ReplaceOptions().upsert(true)
            );
            return record;
        });
    }

    public CompletableFuture<Optional<HomeRecord>> find(UUID ownerId, String name) {
        return supplyAsync(() -> Optional.ofNullable(collection().find(Filters.and(
            Filters.eq("ownerId", ownerId.toString()),
            Filters.eq("nameKey", key(name))
        )).first()).map(this::toRecord));
    }

    public CompletableFuture<List<HomeRecord>> list(UUID ownerId) {
        return supplyAsync(() -> collection()
            .find(Filters.eq("ownerId", ownerId.toString()))
            .sort(Sorts.ascending("nameKey"))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<Long> count(UUID ownerId) {
        return supplyAsync(() -> collection().countDocuments(
            Filters.eq("ownerId", ownerId.toString())
        ));
    }

    public CompletableFuture<Boolean> delete(UUID ownerId, String name) {
        return supplyAsync(() -> collection().deleteOne(Filters.and(
            Filters.eq("ownerId", ownerId.toString()),
            Filters.eq("nameKey", key(name))
        )).getDeletedCount() > 0L);
    }

    private Document toDocument(HomeRecord record) {
        return new Document("ownerId", record.ownerId().toString())
            .append("ownerName", record.ownerName())
            .append("name", record.name())
            .append("nameKey", key(record.name()))
            .append("location", record.location().toDocument())
            .append("createdAt", record.createdAt().toString())
            .append("updatedAt", record.updatedAt().toString());
    }

    private HomeRecord toRecord(Document document) {
        return new HomeRecord(
            UUID.fromString(document.getString("ownerId")),
            document.getString("ownerName"),
            document.getString("name"),
            StoredLocation.fromDocument(document.get("location", Document.class)),
            Instant.parse(document.getString("createdAt")),
            Instant.parse(document.getString("updatedAt"))
        );
    }

    private String key(String name) {
        return name == null ? "home" : name.toLowerCase(java.util.Locale.ROOT).trim();
    }
}
