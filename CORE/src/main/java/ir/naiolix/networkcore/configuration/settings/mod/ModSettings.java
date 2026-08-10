package ir.naiolix.networkcore.configuration.settings.mod;

public record ModSettings(
    ModCommandSettings commands,
    ModPolicySettings policy,
    ModItemSettings items,
    ModMessages messages
) {
}
