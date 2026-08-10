package ir.naiolix.networkcore.core.cores.utility.visibility.disguise;

public record DisguiseRankMeta(
    String name,
    int weight,
    String prefix,
    String suffix
) {

    public static DisguiseRankMeta fallback(String name) {
        String rank = name == null || name.isBlank() ? "default" : name;
        return new DisguiseRankMeta(rank, 0, "", "");
    }
}
