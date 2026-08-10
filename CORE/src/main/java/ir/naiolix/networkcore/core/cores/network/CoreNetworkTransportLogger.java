package ir.naiolix.networkcore.core.cores.network;

import ir.naiolix.networkcore.common.network.NetworkTransportLogger;
import ir.naiolix.networkcore.logger.Logger;

final class CoreNetworkTransportLogger implements NetworkTransportLogger {

    private final Logger logger;

    CoreNetworkTransportLogger(Logger logger) {
        this.logger = logger;
    }

    @Override
    public void info(String message, Object... values) {
        this.logger.info(message, values);
    }

    @Override
    public void warning(String message, Object... values) {
        this.logger.warning(message, values);
    }

    @Override
    public void error(String message, Object... values) {
        this.logger.error(message, values);
    }

    @Override
    public void print(Throwable throwable) {
        this.logger.print(throwable);
    }
}
