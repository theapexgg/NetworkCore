package ir.naiolix.networkcore.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;

public final class SettingsFile extends StaticConfig {

    public static class MONGODB {
        public static String URI = "mongodb://127.0.0.1:27017";
        public static String DATABASE = "networkcore";
        public static int MIN_POOL_SIZE = 2;
        public static int MAX_POOL_SIZE = 32;
        public static int CONNECT_TIMEOUT_MS = 5000;
        public static int SERVER_SELECTION_TIMEOUT_MS = 5000;
        public static int HEALTH_INTERVAL_MS = 10000;
    }

    public static class REDIS {
        public static String URI = "redis://127.0.0.1:6379/0";
    }

    public static class RUNTIME {
        public static int WORKER_THREADS = Math.max(
            2,
            Runtime.getRuntime().availableProcessors() / 2
        );
        public static int WORKER_QUEUE_CAPACITY = 8192;
        public static int SCHEDULER_THREADS = 2;
        public static int SHUTDOWN_TIMEOUT_MS = 5000;
    }

    public static class FREQUENCY {
        public static int DEFAULT_INTERVAL_MS = 1000;
        public static String BYPASS_PERMISSION = "networkcore.frequency.bypass";
    }

    public static class THEME {
        public static String PREFIX = "<gold>"
            + "<bold>NetworkCore</bold></gold> "
            + "<gray>›</gray>";
    }

    public SettingsFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
