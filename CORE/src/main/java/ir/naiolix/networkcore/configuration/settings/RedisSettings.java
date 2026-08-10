package ir.naiolix.networkcore.configuration.settings;

public record RedisSettings(String uri) {

    public RedisSettings {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("Redis URI cannot be blank.");
        }
    }
}
