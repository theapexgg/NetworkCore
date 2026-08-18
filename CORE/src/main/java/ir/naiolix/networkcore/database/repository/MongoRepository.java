package ir.naiolix.networkcore.database.repository;

import com.mongodb.client.MongoCollection;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.database.DatabaseManager;
import org.bson.Document;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;

public abstract class MongoRepository {

    private final DatabaseManager databaseManager;
    private final MongoCollection<Document> collection;
    private final TaskExecutor executor;

    protected MongoRepository(
        DatabaseManager databaseManager,
        TaskExecutor executor,
        String collectionName
    ) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "databaseManager");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.collection = databaseManager.collection(
            Objects.requireNonNull(collectionName, "collectionName")
        );
    }

    protected final MongoCollection<Document> collection() {
        return this.collection;
    }

    protected final boolean databaseAvailable() {
        return this.databaseManager.canAttemptOperations();
    }

    protected final CompletableFuture<Void> runAsync(Runnable operation) {
        if (!databaseAvailable()) {
            return CompletableFuture.failedFuture(databaseOfflineException());
        }

        return this.executor.run(operation);
    }

    protected final <T> CompletableFuture<T> supplyAsync(Callable<T> operation) {
        if (!databaseAvailable()) {
            return CompletableFuture.failedFuture(databaseOfflineException());
        }

        return this.executor.supply(operation);
    }

    private IllegalStateException databaseOfflineException() {
        return new IllegalStateException("MongoDB is offline.");
    }
}
