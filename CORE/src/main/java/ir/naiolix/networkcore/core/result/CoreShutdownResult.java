package ir.naiolix.networkcore.core.result;

public record CoreShutdownResult(
    String coreName,
    CoreResultStatus status,
    String message,
    Throwable cause
) {

    public static CoreShutdownResult success(String coreName) {
        return new CoreShutdownResult(coreName, CoreResultStatus.SUCCESS, "shutdown", null);
    }

    public static CoreShutdownResult failed(String coreName, String message, Throwable cause) {
        return new CoreShutdownResult(coreName, CoreResultStatus.FAILED, message, cause);
    }
}
