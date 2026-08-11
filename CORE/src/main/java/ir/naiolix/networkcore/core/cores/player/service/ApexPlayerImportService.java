package ir.naiolix.networkcore.core.cores.player.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerActivityRepository;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.logger.Logger;
import org.bson.Document;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * One-time Apex {@code players} → NetworkCore {@code players} presence + profileXp import.
 */
public final class ApexPlayerImportService {

    private final DatabaseManager databaseManager;
    private final PlayerActivityRepository repository;
    private final TaskExecutor executor;
    private final Logger logger;

    public ApexPlayerImportService(
        DatabaseManager databaseManager,
        PlayerActivityRepository repository,
        TaskExecutor executor,
        Logger logger
    ) {
        this.databaseManager = databaseManager;
        this.repository = repository;
        this.executor = executor;
        this.logger = logger;
    }

    public CompletableFuture<ImportResult> importAll(String apexDatabase) {
        return this.executor.supply(() -> {
            String database = apexDatabase == null || apexDatabase.isBlank()
                ? "apexcore"
                : apexDatabase.trim();
            MongoCollection<Document> source = this.databaseManager
                .database(database)
                .getCollection("players");

            AtomicInteger imported = new AtomicInteger();
            AtomicInteger failed = new AtomicInteger();
            long total = source.countDocuments();

            try (MongoCursor<Document> cursor = source.find().iterator()) {
                while (cursor.hasNext()) {
                    Document doc = cursor.next();
                    try {
                        if (this.repository.importFromApexBlocking(doc)) {
                            imported.incrementAndGet();
                        } else {
                            failed.incrementAndGet();
                        }
                    } catch (RuntimeException exception) {
                        failed.incrementAndGet();
                        this.logger.warning(
                            "Failed to import Apex player "
                                + doc.getString("_id")
                                + ": "
                                + exception.getMessage()
                        );
                    }
                }
            }

            ImportResult result = new ImportResult(database, total, imported.get(), failed.get());
            this.logger.info(
                "Apex player import finished from "
                    + database
                    + ": imported="
                    + result.imported()
                    + " failed="
                    + result.failed()
                    + " scanned="
                    + result.scanned()
            );
            return result;
        });
    }

    public record ImportResult(String sourceDatabase, long scanned, int imported, int failed) {
    }
}
