package ir.naiolix.networkcore.configuration.settings.grant;

import java.util.List;

public record GrantCommandSettings(
    List<String> grantAliases,
    String grantPermission
) {
}
