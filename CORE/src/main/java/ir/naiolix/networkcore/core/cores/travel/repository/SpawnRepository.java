package ir.naiolix.networkcore.core.cores.travel.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.travel.model.StoredLocation;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class SpawnRepository extends MongoRepository {

    private static final String COLLECTION = "travel_spawn";
    private static final String ID = "network_spawn";

    public SpawnRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> save(StoredLocation location) {
        return runAsync(() -> collection().replaceOne(
            Filters.eq("_id", ID),
            new Document("_id", ID)
                .append("location", location.toDocument())
                .append("updatedAt", Instant.now().toString()),
            new ReplaceOptions().upsert(true)
        ));
    }

    public CompletableFuture<Optional<StoredLocation>> find() {
        return supplyAsync(() -> Optional.ofNullable(collection().find(
            Filters.eq("_id", ID)
        ).first()).map(document -> StoredLocation.fromDocument(
            document.get("location", Document.class)
        )));
    }
}
