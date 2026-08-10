package ir.naiolix.networkcore.velocity.configuration.files;

import net.j4c0b3y.api.config.ConfigHandler;
import net.j4c0b3y.api.config.StaticConfig;

import java.io.File;

public final class VelocitySettingsFile extends StaticConfig {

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

    public VelocitySettingsFile(File file, ConfigHandler handler) {
        super(file, handler);
    }
}
