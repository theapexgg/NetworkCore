package ir.naiolix.networkcore.database;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.configuration.settings.MongoSettings;
import ir.naiolix.networkcore.logger.Logger;
import org.bson.Document;
import org.bson.UuidRepresentation;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class DatabaseManager {

    private final MongoSettings settings;
    private final TaskExecutor executor;
    private final Logger logger;
    private final AtomicReference<DatabaseState> state;
    private volatile MongoClient client;
    private volatile MongoDatabase database;
    private volatile ScheduledFuture<?> healthTask;
    private volatile Instant lastSuccessfulPing;

    public DatabaseManager(
        MongoSettings settings,
        TaskExecutor executor,
        Logger logger
    ) {
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
        this.state = new AtomicReference<>(DatabaseState.STOPPED);
    }

    public void start() {
        if (!this.state.compareAndSet(DatabaseState.STOPPED, DatabaseState.STARTING)) {
            return;
        }

        MongoClientSettings clientSettings = createClientSettings();
        this.client = MongoClients.create(clientSettings);
        this.database = this.client.getDatabase(this.settings.database());
        this.state.set(DatabaseState.OFFLINE);
        scheduleHealthCheck();
    }

    public MongoCollection<Document> collection(String name) {
        MongoDatabase current = this.database;

        if (current == null) {
            throw new IllegalStateException("MongoDB has not been initialized.");
        }

        return current.getCollection(name);
    }

    public MongoDatabase database(String name) {
        MongoClient currentClient = this.client;

        if (currentClient == null) {
            throw new IllegalStateException("MongoDB has not been initialized.");
        }

        return currentClient.getDatabase(name);
    }

    public DatabaseState state() {
        return this.state.get();
    }

    public Instant lastSuccessfulPing() {
        return this.lastSuccessfulPing;
    }

    public MongoSettings settings() {
        return this.settings;
    }

    public void shutdown() {
        this.state.set(DatabaseState.STOPPED);
        ScheduledFuture<?> currentTask = this.healthTask;
        this.healthTask = null;

        if (currentTask != null) {
            currentTask.cancel(false);
        }

        MongoClient currentClient = this.client;
        this.client = null;
        this.database = null;

        if (currentClient != null) {
            currentClient.close();
        }
    }

    private MongoClientSettings createClientSettings() {
        return MongoClientSettings.builder()
            .applyConnectionString(new ConnectionString(this.settings.uri()))
            .uuidRepresentation(UuidRepresentation.STANDARD)
            .applyToConnectionPoolSettings(builder -> builder
                .minSize(this.settings.minPoolSize())
                .maxSize(this.settings.maxPoolSize()))
            .applyToSocketSettings(builder -> builder.connectTimeout(
                this.settings.connectTimeout().toMillis(),
                TimeUnit.MILLISECONDS
            ))
            .applyToClusterSettings(builder -> builder.serverSelectionTimeout(
                this.settings.serverSelectionTimeout().toMillis(),
                TimeUnit.MILLISECONDS
            ))
            .build();
    }

    private void scheduleHealthCheck() {
        this.healthTask = this.executor.scheduleAtFixedRate(
            this::submitHealthCheck,
            Duration.ZERO,
            this.settings.healthInterval()
        );
    }

    private void submitHealthCheck() {
        boolean accepted = this.executor.execute(this::pingBlocking);

        if (!accepted) {
            this.logger.warning(
                "MongoDB health check was deferred because the worker queue is full."
            );
        }
    }

    private void pingBlocking() {
        MongoDatabase current = this.database;

        if (current == null || this.state.get() == DatabaseState.STOPPED) {
            return;
        }

        try {
            current.runCommand(new Document("ping", 1));
            this.lastSuccessfulPing = Instant.now();

            if (this.state.getAndSet(DatabaseState.ONLINE) != DatabaseState.ONLINE) {
                this.logger.info("MongoDB connection is online.");
            }
        } catch (RuntimeException exception) {
            if (this.state.getAndSet(DatabaseState.OFFLINE) != DatabaseState.OFFLINE) {
                this.logger.error("MongoDB connection is offline.");
                this.logger.print(exception);
            }
        }
    }
}
