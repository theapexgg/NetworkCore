package ir.naiolix.networkcore.configuration.settings.grant;

public record GrantSettings(
    GrantCommandSettings commands,
    GrantPolicySettings policy,
    GrantGuiSettings gui,
    GrantMessages messages
) {
}
