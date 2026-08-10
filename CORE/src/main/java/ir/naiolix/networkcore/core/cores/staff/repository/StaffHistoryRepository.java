package ir.naiolix.networkcore.core.cores.staff.repository;

import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class StaffHistoryRepository extends MongoRepository {

    private static final String COLLECTION = "staff_history";

    public StaffHistoryRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("senderId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("channel"), new IndexOptions());
            collection().createIndex(Indexes.descending("createdAt"), new IndexOptions());
        });
    }

    public CompletableFuture<Void> record(
        UUID senderId,
        String senderName,
        StaffChannel channel,
        String sourceServer,
        String message,
        Instant createdAt
    ) {
        return runAsync(() -> collection().insertOne(new Document()
            .append("senderId", senderId.toString())
            .append("senderName", senderName)
            .append("channel", channel.name())
            .append("sourceServer", sourceServer)
            .append("message", message)
            .append("createdAt", createdAt.toString())));
    }
}
