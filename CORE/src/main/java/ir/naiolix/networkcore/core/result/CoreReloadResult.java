package ir.naiolix.networkcore.core.result;

public record CoreReloadResult(
    String coreName,
    CoreResultStatus status,
    String message,
    Throwable cause
) {

    public static CoreReloadResult success(String coreName) {
        return new CoreReloadResult(coreName, CoreResultStatus.SUCCESS, "reloaded", null);
    }

    public static CoreReloadResult failed(String coreName, String message, Throwable cause) {
        return new CoreReloadResult(coreName, CoreResultStatus.FAILED, message, cause);
    }
}
