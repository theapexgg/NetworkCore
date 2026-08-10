package ir.naiolix.networkcore.core.cores.report.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Updates;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class ReportBanRepository extends MongoRepository {

    private static final String COLLECTION = "report_bans";

    public ReportBanRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("targetId", "active"), new IndexOptions());
            collection().createIndex(Indexes.descending("createdAt"), new IndexOptions());
        });
    }

    public CompletableFuture<Boolean> ban(
        UUID targetId,
        String targetName,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return supplyAsync(() -> {
            Instant now = Instant.now();
            Document document = new Document("_id", targetId.toString())
                .append("targetId", targetId.toString())
                .append("targetName", targetName)
                .append("issuerId", issuerId == null ? null : issuerId.toString())
                .append("issuerName", issuerName)
                .append("reason", reason)
                .append("active", true)
                .append("createdAt", now.toString())
                .append("updatedAt", now.toString());
            collection().replaceOne(
                Filters.eq("_id", targetId.toString()),
                document,
                new ReplaceOptions().upsert(true)
            );
            return true;
        });
    }

    public CompletableFuture<Boolean> revoke(UUID targetId, UUID issuerId, String reason) {
        return supplyAsync(() -> collection().updateOne(
            Filters.and(Filters.eq("_id", targetId.toString()), Filters.eq("active", true)),
            Updates.combine(
                Updates.set("active", false),
                Updates.set("revokedBy", issuerId == null ? null : issuerId.toString()),
                Updates.set("revokeReason", reason),
                Updates.set("updatedAt", Instant.now().toString())
            )
        ).getModifiedCount() > 0L);
    }

    public CompletableFuture<Optional<String>> activeReason(UUID targetId) {
        return supplyAsync(() -> Optional.ofNullable(collection().find(
            Filters.and(Filters.eq("_id", targetId.toString()), Filters.eq("active", true))
        ).first()).map(document -> document.getString("reason")));
    }
}
