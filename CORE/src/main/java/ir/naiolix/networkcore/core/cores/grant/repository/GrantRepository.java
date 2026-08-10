package ir.naiolix.networkcore.core.cores.grant.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import ir.naiolix.networkcore.api.grant.GrantRecord;
import ir.naiolix.networkcore.api.grant.GrantRequest;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class GrantRepository extends MongoRepository {

    private static final String COLLECTION = "grants";

    public GrantRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("targetId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("issuerId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("groupName"), new IndexOptions());
            collection().createIndex(Indexes.descending("createdAt"), new IndexOptions());
        });
    }

    public CompletableFuture<GrantRecord> save(GrantRequest request) {
        return supplyAsync(() -> {
            GrantRecord record = new GrantRecord(
                UUID.randomUUID(),
                request.targetId(),
                request.targetName(),
                request.issuerId(),
                request.issuerName(),
                request.groupName(),
                Instant.now(),
                request.expiresAt(),
                request.reason(),
                request.sourceServer()
            );
            collection().replaceOne(
                Filters.eq("_id", record.id().toString()),
                toDocument(record),
                new ReplaceOptions().upsert(true)
            );
            return record;
        });
    }

    public CompletableFuture<List<GrantRecord>> history(UUID targetId, int limit, int skip) {
        return supplyAsync(() -> collection()
            .find(Filters.eq("targetId", targetId.toString()))
            .sort(Sorts.descending("createdAt"))
            .skip(Math.max(0, skip))
            .limit(Math.max(1, limit))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    private Document toDocument(GrantRecord record) {
        return new Document("_id", record.id().toString())
            .append("targetId", record.targetId().toString())
            .append("targetName", record.targetName())
            .append("issuerId", record.issuerId().toString())
            .append("issuerName", record.issuerName())
            .append("groupName", record.groupName())
            .append("createdAt", record.createdAt().toString())
            .append("expiresAt", record.expiresAt() == null ? null : record.expiresAt().toString())
            .append("reason", record.reason())
            .append("sourceServer", record.sourceServer());
    }

    private GrantRecord toRecord(Document document) {
        return new GrantRecord(
            UUID.fromString(document.getString("_id")),
            UUID.fromString(document.getString("targetId")),
            document.getString("targetName"),
            UUID.fromString(document.getString("issuerId")),
            document.getString("issuerName"),
            document.getString("groupName"),
            Instant.parse(document.getString("createdAt")),
            instant(document.getString("expiresAt")),
            document.getString("reason"),
            document.getString("sourceServer")
        );
    }

    private Instant instant(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(Instant::parse)
            .orElse(null);
    }
}
