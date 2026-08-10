package ir.naiolix.networkcore.core.cores.report.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ir.naiolix.networkcore.api.report.ReportRecord;
import ir.naiolix.networkcore.api.report.ReportStatus;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class ReportRepository extends MongoRepository {

    private static final String COLLECTION = "reports";

    public ReportRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("status"), new IndexOptions());
            collection().createIndex(Indexes.ascending("targetId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("reporterId"), new IndexOptions());
            collection().createIndex(Indexes.descending("createdAt"), new IndexOptions());
        });
    }

    public CompletableFuture<ReportRecord> create(
        UUID reporterId,
        String reporterName,
        UUID targetId,
        String targetName,
        String sourceServer,
        String reason
    ) {
        return supplyAsync(() -> {
            Instant now = Instant.now();
            ReportRecord record = new ReportRecord(
                UUID.randomUUID(),
                reporterId,
                reporterName,
                targetId,
                targetName,
                sourceServer,
                reason,
                ReportStatus.OPEN,
                null,
                null,
                now,
                now
            );
            collection().replaceOne(
                Filters.eq("_id", record.id().toString()),
                toDocument(record),
                new ReplaceOptions().upsert(true)
            );
            return record;
        });
    }

    public CompletableFuture<List<ReportRecord>> openReports(int limit, int skip) {
        return reportsByStatus(List.of(ReportStatus.OPEN, ReportStatus.CLAIMED), limit, skip);
    }

    public CompletableFuture<List<ReportRecord>> reportsByStatus(
        List<ReportStatus> statuses,
        int limit,
        int skip
    ) {
        List<String> statusNames = statuses.stream()
            .map(ReportStatus::name)
            .toList();

        return supplyAsync(() -> collection()
            .find(Filters.in("status", statusNames))
            .sort(Sorts.descending("createdAt"))
            .skip(Math.max(0, skip))
            .limit(Math.max(1, limit))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<Boolean> updateStatus(
        UUID reportId,
        ReportStatus status,
        UUID handlerId,
        String handlerName
    ) {
        return supplyAsync(() -> collection().updateOne(
            Filters.eq("_id", reportId.toString()),
            Updates.combine(
                Updates.set("status", status.name()),
                Updates.set("handlerId", handlerId == null ? null : handlerId.toString()),
                Updates.set("handlerName", handlerName),
                Updates.set("updatedAt", Instant.now().toString())
            )
        ).getModifiedCount() > 0L);
    }

    private Document toDocument(ReportRecord record) {
        return new Document("_id", record.id().toString())
            .append("reporterId", record.reporterId().toString())
            .append("reporterName", record.reporterName())
            .append("targetId", record.targetId().toString())
            .append("targetName", record.targetName())
            .append("sourceServer", record.sourceServer())
            .append("reason", record.reason())
            .append("status", record.status().name())
            .append("handlerId", record.handlerId() == null ? null : record.handlerId().toString())
            .append("handlerName", record.handlerName())
            .append("createdAt", record.createdAt().toString())
            .append("updatedAt", record.updatedAt().toString());
    }

    private ReportRecord toRecord(Document document) {
        return new ReportRecord(
            UUID.fromString(document.getString("_id")),
            UUID.fromString(document.getString("reporterId")),
            document.getString("reporterName"),
            UUID.fromString(document.getString("targetId")),
            document.getString("targetName"),
            document.getString("sourceServer"),
            document.getString("reason"),
            ReportStatus.valueOf(document.getString("status")),
            uuid(document.getString("handlerId")),
            document.getString("handlerName"),
            Instant.parse(document.getString("createdAt")),
            Instant.parse(document.getString("updatedAt"))
        );
    }

    private UUID uuid(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(UUID::fromString)
            .orElse(null);
    }
}
