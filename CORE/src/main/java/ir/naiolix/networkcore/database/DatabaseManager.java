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

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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

    public DatabaseState state() {
        return this.state.get();
    }

    public Instant lastSuccessfulPing() {
        return this.lastSuccessfulPing;
    }

    public MongoSettings settings() {
        return this.settings;
    }

    public boolean canAttemptOperations() {
        DatabaseState currentState = this.state.get();

        if (currentState == DatabaseState.STOPPED || this.database == null) {
            return false;
        }

        if (currentState == DatabaseState.ONLINE || this.lastSuccessfulPing != null) {
            return true;
        }

        return canOpenSocketToConfiguredHost();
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
            try {
                currentClient.close();
            } catch (Throwable throwable) {
                this.logger.warning(
                    "MongoDB client close failed after the connection was already stopping."
                );
            }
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
            if (!canOpenSocketToConfiguredHost()) {
                markOffline();
                return;
            }

            current.runCommand(new Document("ping", 1));

            if (this.state.get() == DatabaseState.STOPPED) {
                return;
            }

            this.lastSuccessfulPing = Instant.now();

            if (this.state.getAndSet(DatabaseState.ONLINE) != DatabaseState.ONLINE) {
                this.logger.info("MongoDB connection is online.");
            }
        } catch (RuntimeException exception) {
            markOffline();
        }
    }

    private void markOffline() {
        if (this.state.get() == DatabaseState.STOPPED) {
            return;
        }

        if (this.state.getAndSet(DatabaseState.OFFLINE) != DatabaseState.OFFLINE) {
            this.logger.warning(
                "MongoDB connection is offline; database-backed features will wait for reconnect."
            );
        }
    }

    private boolean canOpenSocketToConfiguredHost() {
        List<String> hosts;

        try {
            hosts = new ConnectionString(this.settings.uri()).getHosts();
        } catch (RuntimeException exception) {
            return true;
        }

        if (hosts == null || hosts.isEmpty()) {
            return true;
        }

        for (String hostEntry : hosts) {
            if (canOpenSocket(hostEntry)) {
                return true;
            }
        }

        return false;
    }

    private boolean canOpenSocket(String hostEntry) {
        HostAndPort target = parseHost(hostEntry);

        if (target == null) {
            return true;
        }

        try (Socket socket = new Socket()) {
            socket.connect(
                new InetSocketAddress(target.host(), target.port()),
                (int) this.settings.connectTimeout().toMillis()
            );
            return true;
        } catch (RuntimeException exception) {
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private HostAndPort parseHost(String hostEntry) {
        if (hostEntry == null || hostEntry.isBlank()) {
            return null;
        }

        String host = hostEntry.trim();
        int port = 27017;

        if (host.startsWith("[")) {
            int end = host.indexOf(']');

            if (end < 0) {
                return null;
            }

            String rawHost = host.substring(1, end);

            if (end + 2 < host.length() && host.charAt(end + 1) == ':') {
                port = parsePort(host.substring(end + 2));
            }

            return new HostAndPort(rawHost, port);
        }

        int separator = host.lastIndexOf(':');

        if (separator > -1 && host.indexOf(':') == separator) {
            port = parsePort(host.substring(separator + 1));
            host = host.substring(0, separator);
        }

        return new HostAndPort(host, port);
    }

    private int parsePort(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 27017;
        }
    }

    private record HostAndPort(String host, int port) { }
}

