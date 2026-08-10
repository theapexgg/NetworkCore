package ir.naiolix.networkcore.configuration.settings.mod;

public record ModPolicySettings(
    boolean restoreOnQuit,
    boolean cancelDamage,
    boolean cancelDrops,
    boolean cancelInventoryClick
) {
}
