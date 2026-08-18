package ir.naiolix.networkcore.core.cores.messaging.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class IgnoreRepository extends MongoRepository {

    private static final String COLLECTION = "ignores";

    public IgnoreRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("viewerId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("targetId"), new IndexOptions());
            collection().createIndex(
                Indexes.compoundIndex(Indexes.ascending("viewerId"), Indexes.ascending("targetId")),
                new IndexOptions().unique(true)
            );
        });
    }

    public CompletableFuture<Boolean> isIgnoring(UUID viewerId, UUID targetId) {
        if (!databaseAvailable()) {
            return CompletableFuture.completedFuture(false);
        }

        return supplyAsync(() -> collection().countDocuments(filter(viewerId, targetId)) > 0L);
    }

    public CompletableFuture<Boolean> ignore(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return supplyAsync(() -> {
            String documentId = documentId(viewerId, targetId);
            Document document = new Document("_id", documentId)
                .append("viewerId", viewerId.toString())
                .append("viewerName", viewerName)
                .append("viewerNameLower", viewerName.toLowerCase(Locale.ROOT))
                .append("targetId", targetId.toString())
                .append("targetName", targetName)
                .append("targetNameLower", targetName.toLowerCase(Locale.ROOT))
                .append("createdAt", Instant.now().toString());

            collection().replaceOne(
                Filters.eq("_id", documentId),
                document,
                new ReplaceOptions().upsert(true)
            );
            return true;
        });
    }

    public CompletableFuture<Boolean> unignore(UUID viewerId, UUID targetId) {
        return supplyAsync(() -> collection().deleteOne(filter(viewerId, targetId))
            .getDeletedCount() > 0L);
    }

    public CompletableFuture<List<String>> ignoredNames(UUID viewerId) {
        return supplyAsync(() -> collection()
            .find(Filters.eq("viewerId", viewerId.toString()))
            .map(document -> document.getString("targetName"))
            .into(new java.util.ArrayList<>()));
    }

    private Bson filter(UUID viewerId, UUID targetId) {
        return Filters.and(
            Filters.eq("viewerId", viewerId.toString()),
            Filters.eq("targetId", targetId.toString())
        );
    }

    private String documentId(UUID viewerId, UUID targetId) {
        return viewerId + ":" + targetId;
    }
}
