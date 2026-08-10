package ir.naiolix.networkcore.logger;

import lombok.extern.log4j.Log4j2;

@Log4j2(topic = "NetworkCore")
public final class Logger {

    public void info(String message, Object... values) {
        log.info(message, values);
    }

    public void error(String message, Object... values) {
        log.error(message, values);
    }

    public void warning(String message, Object... values) {
        log.warn(message, values);
    }

    public void print(Throwable throwable) {
        log.error("NetworkCore caught an exception.", throwable);
    }
}
