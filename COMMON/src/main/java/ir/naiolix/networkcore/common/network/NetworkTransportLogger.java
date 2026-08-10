package ir.naiolix.networkcore.common.network;

public interface NetworkTransportLogger {

    void info(String message, Object... values);

    void warning(String message, Object... values);

    void error(String message, Object... values);

    void print(Throwable throwable);
}
