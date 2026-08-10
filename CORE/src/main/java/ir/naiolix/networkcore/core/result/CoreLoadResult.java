package ir.naiolix.networkcore.core.result;

public record CoreLoadResult(
    String coreName,
    CoreResultStatus status,
    String message,
    Throwable cause
) {

    public static CoreLoadResult success(String coreName) {
        return new CoreLoadResult(coreName, CoreResultStatus.SUCCESS, "loaded", null);
    }

    public static CoreLoadResult failed(String coreName, String message, Throwable cause) {
        return new CoreLoadResult(coreName, CoreResultStatus.FAILED, message, cause);
    }
}
