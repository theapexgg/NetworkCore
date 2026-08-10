package ir.naiolix.networkcore.velocity.logger;

import org.slf4j.Logger;

public final class VelocityLogger {

    private final Logger logger;

    public VelocityLogger(Logger logger) {
        this.logger = logger;
    }

    public void info(String message, Object... arguments) {
        this.logger.info(message, arguments);
    }

    public void error(String message, Object... arguments) {
        this.logger.error(message, arguments);
    }

    public void warning(String message, Object... arguments) {
        this.logger.warn(message, arguments);
    }

    public void print(Throwable throwable) {
        this.logger.error("NetworkCore Velocity failure", throwable);
    }
}
