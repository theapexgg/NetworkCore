package ir.naiolix.networkcore.velocity.network;

import ir.naiolix.networkcore.common.network.NetworkTransportLogger;
import ir.naiolix.networkcore.velocity.logger.VelocityLogger;

public final class VelocityNetworkTransportLogger implements NetworkTransportLogger {

    private final VelocityLogger logger;

    public VelocityNetworkTransportLogger(VelocityLogger logger) {
        this.logger = logger;
    }

    @Override
    public void info(String message, Object... arguments) {
        this.logger.info(message, arguments);
    }

    @Override
    public void warning(String message, Object... arguments) {
        this.logger.warning(message, arguments);
    }

    @Override
    public void error(String message, Object... arguments) {
        this.logger.error(message, arguments);
    }

    @Override
    public void print(Throwable throwable) {
        this.logger.print(throwable);
    }
}
